package com.akdhu.social.component.lock;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;


public interface StripeLock<L extends Lock> {
    L stripeOf(String key);

    <R> R lockModel(String key, Supplier<R> doSome);

    <R> R lockModel(String key, long lockWaitTime, TimeUnit unit, Supplier<R> doSome);



}
