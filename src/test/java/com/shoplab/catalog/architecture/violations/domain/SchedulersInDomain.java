package com.shoplab.catalog.architecture.violations.domain;

import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

/** Fixture: a domain class that picks a thread, which the rule of the plain domain forbids. */
public class SchedulersInDomain {

    public Scheduler elsewhere() {
        return Schedulers.boundedElastic();
    }
}
