package unam.fc.concurrent.p5monitores;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class SimpleReadWriteLockK implements ReadWriteLock {
    int readers;          // cuantos lectores hay adentro ahorita
    int maxReaders;       // limite K de lectores que pueden entrar al mismo tiempo
    boolean writer;       // true si hay un escritor adentro
    Lock lock;            // candado interno para proteger las variables de arriba
    Condition condition;  // sala de espera donde se duermen lectores y escritores
    Lock readLock, writeLock;

    public SimpleReadWriteLockK(int k) {
        if (k <= 0) {
            throw new IllegalArgumentException("K debe ser mayor a 0"); // por si pasan un valor invalido
        }
        this.maxReaders = k; // guardamos el limite K
        writer = false;
        readers = 0;
        lock = new ReentrantLock();
        condition = lock.newCondition();
        readLock = new ReadLock();
        writeLock = new WriteLock();
    }

    public Lock readLock()  { return readLock; }
    public Lock writeLock() { return writeLock; }

    class ReadLock implements Lock {
        public void lock() {
            SimpleReadWriteLockK.this.lock.lock(); // tomamos el candado interno
            try {
                // si hay un escritor o ya se lleno el cupo K de lectores, me duermo
                while (writer || readers >= maxReaders) {
                    condition.await();
                }
                readers++; // ya pude entrar, sumo un lector
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                SimpleReadWriteLockK.this.lock.unlock(); // soltamos el candado interno
            }
        }

        public void unlock() {
            SimpleReadWriteLockK.this.lock.lock(); // tomamos el candado interno
            try {
                readers--; // salgo y resto un lector
                // avisamos a todos siempre que sale un lector, porque pudo haberse liberado
                // un lugar para otro lector (si estabamos en K) o ya no queda nadie (readers == 0) para un escritor
                condition.signalAll();
            } finally {
                SimpleReadWriteLockK.this.lock.unlock(); // soltamos el candado interno
            }
        }

        public void lockInterruptibly() { throw new UnsupportedOperationException(); }
        public boolean tryLock() { throw new UnsupportedOperationException(); }
        public boolean tryLock(long time, TimeUnit unit) { throw new UnsupportedOperationException(); }
        public Condition newCondition() { throw new UnsupportedOperationException(); }
    }

    class WriteLock implements Lock {
        public void lock() {
            SimpleReadWriteLockK.this.lock.lock(); // tomamos el candado interno
            try {
                // el escritor no puede entrar si hay algun lector o si ya hay otro escritor
                while (readers > 0 || writer) {
                    condition.await();
                }
                writer = true; // marco que ya hay un escritor adentro
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                SimpleReadWriteLockK.this.lock.unlock(); // soltamos el candado interno
            }
        }

        public void unlock() {
            SimpleReadWriteLockK.this.lock.lock(); // tomamos el candado interno
            try {
                writer = false; // ya termine de escribir
                condition.signalAll(); // despierto a todos (lectores o escritores) para que compitan
            } finally {
                SimpleReadWriteLockK.this.lock.unlock(); // soltamos el candado interno
            }
        }

        public void lockInterruptibly() { throw new UnsupportedOperationException(); }
        public boolean tryLock() { throw new UnsupportedOperationException(); }
        public boolean tryLock(long time, TimeUnit unit) { throw new UnsupportedOperationException(); }
        public Condition newCondition() { throw new UnsupportedOperationException(); }
    }
}