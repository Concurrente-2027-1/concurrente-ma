package unam.fc.concurrent.p5monitores;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReadWriteLock;

/*
 * Pruebas de MultiWriterFifoReadWriteLock.
 *  1. Dos escritores coexisten
 *  2. Un lector dentro bloquea a un escritor.
 *  3. Un escritor dentro bloquea a un lector.
 *  4. Varios lectores coexisten.
 *  5. nunca hay lectores y escritores a la vez.
 */
public class TestMultiWriterFifo {
    static void check(boolean ok, String msg) {
        System.out.println((ok ? "[OK]   " : "[FALLO] ") + msg);
        if (!ok) System.exit(1);
    }

    public static void main(String[] args) throws Exception {
        ExecutorService ex = Executors.newCachedThreadPool();

        // 1. Dos escritores en la SC al mismo tiempo
        {
            ReadWriteLock rw = new MultiWriterFifoReadWriteLock();
            CyclicBarrier barrera = new CyclicBarrier(2);
            Callable<Boolean> w = () -> {
                rw.writeLock().lock();
                try { barrera.await(2, TimeUnit.SECONDS); return true; }
                catch (TimeoutException | BrokenBarrierException e) { return false; }
                finally { rw.writeLock().unlock(); }
            };
            Future<Boolean> f1 = ex.submit(w), f2 = ex.submit(w);
            check(f1.get() && f2.get(), "1. Dos escritores coexisten en la seccion critica");
        }

        // 2. Lector dentro -> escritor espera (propiedad a)
        {
            ReadWriteLock rw = new MultiWriterFifoReadWriteLock();
            rw.readLock().lock();
            CountDownLatch entro = new CountDownLatch(1);
            ex.submit(() -> { rw.writeLock().lock(); entro.countDown(); rw.writeLock().unlock(); });
            check(!entro.await(300, TimeUnit.MILLISECONDS), "2a. Escritor bloqueado mientras hay un lector dentro");
            rw.readLock().unlock();
            check(entro.await(2, TimeUnit.SECONDS), "2b. Escritor entra cuando sale el lector");
        }

        // 3. Escritor dentro -> lector espera (propiedad b)
        {
            ReadWriteLock rw = new MultiWriterFifoReadWriteLock();
            rw.writeLock().lock();
            CountDownLatch entro = new CountDownLatch(1);
            ex.submit(() -> { rw.readLock().lock(); entro.countDown(); rw.readLock().unlock(); });
            check(!entro.await(300, TimeUnit.MILLISECONDS), "3a. Lector bloqueado mientras hay un escritor dentro");
            rw.writeLock().unlock();
            check(entro.await(2, TimeUnit.SECONDS), "3b. Lector entra cuando sale el escritor");
        }

        // 4. Varios lectores a la vez
        {
            ReadWriteLock rw = new MultiWriterFifoReadWriteLock();
            CyclicBarrier barrera = new CyclicBarrier(3);
            Callable<Boolean> r = () -> {
                rw.readLock().lock();
                try { barrera.await(2, TimeUnit.SECONDS); return true; }
                catch (TimeoutException | BrokenBarrierException e) { return false; }
                finally { rw.readLock().unlock(); }
            };
            Future<Boolean> a = ex.submit(r), b = ex.submit(r), c = ex.submit(r);
            check(a.get() && b.get() && c.get(), "4. Tres lectores coexisten en la seccion critica");
        }

        // 5. Estres: nunca lectores y escritores juntos
        {
            ReadWriteLock rw = new MultiWriterFifoReadWriteLock();
            AtomicInteger lectores = new AtomicInteger(), escritores = new AtomicInteger();
            AtomicInteger violaciones = new AtomicInteger(), maxEscritores = new AtomicInteger();
            int hilos = 16, iter = 2000;
            CountDownLatch fin = new CountDownLatch(hilos);
            for (int i = 0; i < hilos; i++) {
                final boolean escribe = i % 3 == 0;
                ex.submit(() -> {
                    for (int k = 0; k < iter; k++) {
                        if (escribe) {
                            rw.writeLock().lock();
                            try {
                                int w = escritores.incrementAndGet();
                                maxEscritores.accumulateAndGet(w, Math::max);
                                if (lectores.get() > 0) violaciones.incrementAndGet();
                                Thread.onSpinWait();
                                escritores.decrementAndGet();
                            } finally { rw.writeLock().unlock(); }
                        } else {
                            rw.readLock().lock();
                            try {
                                lectores.incrementAndGet();
                                if (escritores.get() > 0) violaciones.incrementAndGet();
                                Thread.onSpinWait();
                                lectores.decrementAndGet();
                            } finally { rw.readLock().unlock(); }
                        }
                    }
                    fin.countDown();
                });
            }
            check(fin.await(30, TimeUnit.SECONDS), "5a. Estres termina (sin deadlock)");
            check(violaciones.get() == 0, "5b. Cero violaciones lector/escritor (" + hilos * iter + " accesos)");
            System.out.println("       maximo de escritores simultaneos observado: " + maxEscritores.get());
        }
        ex.shutdown();
        System.out.println("Todas las pruebas pasaron.");
    }
}

