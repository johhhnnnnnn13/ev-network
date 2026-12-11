package com.evnetwork;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class EvNetworkApplication {
  public static void main(String[] args) {
    var context = SpringApplication.run(EvNetworkApplication.class, args);
    if (java.util.Arrays.asList(args).contains("--import")) {
      System.exit(SpringApplication.exit(context));
    }
  }
}
