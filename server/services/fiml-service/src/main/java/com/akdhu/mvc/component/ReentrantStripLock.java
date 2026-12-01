package com.akdhu.mvc.component;

import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

@Slf4j
public class ReentrantStripLock implements StripLock<ReentrantLock> {
    private final int lockNum;
    private final ReentrantLock[] locks;

    public ReentrantStripLock() {
        this.lockNum = 64;
        this.locks = new ReentrantLock[lockNum];
        Arrays.setAll(locks, i -> new ReentrantLock());
    }

    public ReentrantStripLock(int lockNum) {
        this.lockNum = lockNum;
        this.locks = new ReentrantLock[lockNum];
        Arrays.setAll(locks, i -> new ReentrantLock());
    }

    @Override
    public ReentrantLock stripOf(String key) {
        return locks[(key.hashCode() & 0x7fffffff) % lockNum];
    }

    @Override
    public <R> R lockModel(String key, Supplier<R> doSome) {
        return lockModel(key,2L,TimeUnit.SECONDS,doSome);
    }

    @Override
    public <R> R lockModel(String key, long waitTime, TimeUnit unit, Supplier<R> doSome) {
        ReentrantLock lockObject = stripOf(key);

        boolean tryLock;
        try {
            tryLock = waitTime > 0 ? lockObject.tryLock(waitTime, unit) : lockObject.tryLock();
        } catch (InterruptedException e) {
            log.error("线程:{}等待被中断", Thread.currentThread().threadId());
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
        if (tryLock) {
            log.info("线程:{}获取锁成功", Thread.currentThread().threadId());
            try {
                return doSome.get();
            } finally {
                log.info("线程:{}尝试释放锁", Thread.currentThread().threadId());
                lockObject.unlock();
            }

        } else {
            log.info("线程:{}获取锁失败。等待时间:{}/{}", Thread.currentThread().threadId(), waitTime, unit);
            return null;
        }

    }
}
