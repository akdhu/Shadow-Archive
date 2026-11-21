/*
* 条带锁模型，每个锁对象都是ReentrantLock
* */
package com.akdhu.social.component.lock.impl;

import com.akdhu.social.component.lock.StripeLock;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

@Slf4j
public class ReentrantStripLock implements StripeLock<ReentrantLock> {


    private final int lockNum;
    private final ReentrantLock[] locks;

    public ReentrantStripLock() {
        lockNum = 64;
        locks = new ReentrantLock[lockNum];
        Arrays.setAll(locks, i -> new ReentrantLock());
    }

    public ReentrantStripLock(int lockNum) {
        this.lockNum = lockNum;
        locks = new ReentrantLock[lockNum];
        Arrays.setAll(locks, i -> new ReentrantLock());
    }

    public ReentrantStripLock(int lockNum, ReentrantLock[] locks) {
        this.lockNum = lockNum;
        this.locks = locks;
        Arrays.setAll(locks, i -> new ReentrantLock());
    }


    /*
    * hash命中计算锁的获取
    * @param key 锁对象的颗粒度，根据key计算的hash值模与锁的数量计算出锁的位置
    * */
    @Override
    public ReentrantLock stripeOf(String key) {
        return locks[(key.hashCode() & 0x7fffffff) % lockNum];
    }

    @Override
    public <R> R lockModel(String key, Supplier<R> doSome) {
        return lockModel(key,0, TimeUnit.SECONDS,doSome);
    }

    /**
    * @param key 锁对象的颗粒度，根据key计算的hash值模与锁的数量计算出锁的位置
    * @param lockWaitTime 没有抢到锁时最多等待的时间
    * @param unit 时间单位
    * @param doSome 锁内执行的业务
    * @return 业务的结果，超时返回null
    * */
    @Override
    public <R> R lockModel(String key, long lockWaitTime, TimeUnit unit, Supplier<R> doSome) {
        Lock lock = stripeOf(key);

        boolean tryLock;
        try {
            tryLock = lockWaitTime > 0 ? lock.tryLock(lockWaitTime, unit) : lock.tryLock();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("线程:{}等待中断", Thread.currentThread().threadId());
            throw new RuntimeException(e);
        }

        if (tryLock) {
            long curThread = Thread.currentThread().threadId();
            try {
                log.info("线程:{}获取锁成功", curThread);
                return doSome.get();
            } finally {
                log.info("线程:{}释放锁", curThread);
                lock.unlock();
            }
        } else {
            log.warn("线程:{}等待超时\n等待时间:{}{}",Thread.currentThread().threadId(),lockWaitTime,unit);
            return null;
        }
    }

}
