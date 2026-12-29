package com.ojjudge.worker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Prints the P0 skeleton banner after the context is ready. */
@Component
public class WorkerSkeletonLogger implements ApplicationRunner {

  static final String STARTED_MESSAGE = "Worker skeleton started, judge consumer not enabled";

  private static final Logger log = LoggerFactory.getLogger(WorkerSkeletonLogger.class);

  @Override
  public void run(ApplicationArguments args) {
    log.info(STARTED_MESSAGE);
  }
}
