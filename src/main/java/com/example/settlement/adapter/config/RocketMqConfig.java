package com.example.settlement.adapter.config;

import org.apache.rocketmq.spring.autoconfigure.RocketMQAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("real-mq")
@Import(RocketMQAutoConfiguration.class)
public class RocketMqConfig {
}
