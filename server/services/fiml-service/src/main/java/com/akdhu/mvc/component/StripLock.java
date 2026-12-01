/**
* 条带锁模型规范
* */
package com.akdhu.mvc.component;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.function.Supplier;

public interface StripLock<L extends Lock> {
    L stripOf(String key);

    <R> R lockModel(String key,Supplier<R> soSome);

    <R> R lockModel(String key, long waitTime, TimeUnit unit, Supplier<R> doSome);
}
