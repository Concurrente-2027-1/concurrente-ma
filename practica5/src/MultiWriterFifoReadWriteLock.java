package unam.fc.concurrent.p5monitores;

/*
 * MultiWriterFifoReadWriteLock.java
 *
 * En esta clase se usó como base la clase FIFOReadWriteLock.java
 * y solo se le hicieron las modificacioes solicitadas en el ejercicio 2
 */

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * First-in First-out readers/writers lock.
 * @author Maurice Herlihy
 */
public class MultiWriterFifoReadWriteLock implements ReadWriteLock {
  int readAcquires; // read acquires since start
  int readReleases; // read releases since start
  int writers;      // writers present (waiting for readers or inside)
  Lock metaLock;    // short-term synchronization
  Condition condition;
  Lock readLock;    // readers apply here
  Lock writeLock;   // writers apply here

  public MultiWriterFifoReadWriteLock() {
    readAcquires = readReleases = 0;
    // Uno de los princicpales cambios que se hicieron explicado en el documento
    writers   = 0;
    metaLock  = new ReentrantLock();
    condition = metaLock.newCondition();
    readLock  = new ReadLock();
    writeLock = new WriteLock();
  }

  public Lock readLock() {
    return readLock;
  }

  public Lock writeLock() {
    return writeLock;
  }

  private class ReadLock implements Lock {
    public void lock() {
      metaLock.lock();
      try {
        while (writers > 0) // hay un escritor 
          condition.awaitUninterruptibly();
        readAcquires++;
      } finally {
        metaLock.unlock();
      }
    }
    public void unlock() {
      metaLock.lock();
      try {
        readReleases++;
        if (readAcquires == readReleases)  // ya no hay lectores, despierta a los escritores
          condition.signalAll();
      } finally {
        metaLock.unlock();
      }
    }
    public void lockInterruptibly() throws InterruptedException {
      throw new UnsupportedOperationException();
    }

    public boolean tryLock() {
      throw new UnsupportedOperationException();
    }

    public boolean tryLock(long time, TimeUnit unit) throws InterruptedException {
      throw new UnsupportedOperationException();
    }

    public Condition newCondition() {
      throw new UnsupportedOperationException();
    }
  }

  private class WriteLock implements Lock {
    public void lock() {
      metaLock.lock();
      try {
        writers++;  // levanto la mano: no entran lectores nuevos
        while (readAcquires != readReleases) // espero solo a los lectores actuales
          condition.awaitUninterruptibly();
      } finally {
        metaLock.unlock();
      }
    }
    public void unlock() {
      metaLock.lock();
      try {
        writers--;
        if (writers == 0)  // ultimo escritor: ya pueden entrar lectores
          condition.signalAll();
      } finally {
        metaLock.unlock();
      }
    }
    public void lockInterruptibly() throws InterruptedException {
      throw new UnsupportedOperationException();
    }

    public boolean tryLock() {
      throw new UnsupportedOperationException();
    }

    public boolean tryLock(long time, TimeUnit unit) throws InterruptedException {
      throw new UnsupportedOperationException();
    }

    public Condition newCondition() {
      throw new UnsupportedOperationException();
    }
  }
}
