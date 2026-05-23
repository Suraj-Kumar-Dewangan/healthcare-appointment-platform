package com.healthcare.appointments.config;

import org.springframework.amqp.core.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
public class RabbitConfig {

    @Value("${app.rabbit.exchange}") private String exchange;
    @Value("${app.rabbit.routing-key}") private String routingKey;
    @Value("${app.rabbit.queue}") private String queue;
    @Value("${app.rabbit.dlx}") private String dlx;
    @Value("${app.rabbit.dlq}") private String dlq;

    @Bean
    TopicExchange appointmentsExchange() { return new TopicExchange(exchange, true, false); }

    @Bean
    TopicExchange appointmentsDlx() { return new TopicExchange(dlx, true, false); }

    @Bean
    Queue appointmentsQueue() {
        return QueueBuilder.durable(queue)
                .withArguments(Map.of(
                        "x-dead-letter-exchange", dlx,
                        "x-dead-letter-routing-key", routingKey
                ))
                .build();
    }

    @Bean
    Queue appointmentsDlq() { return QueueBuilder.durable(dlq).build(); }

    @Bean
    Binding queueBinding() {
        return BindingBuilder.bind(appointmentsQueue()).to(appointmentsExchange()).with(routingKey);
    }

    @Bean
    Binding dlqBinding() {
        return BindingBuilder.bind(appointmentsDlq()).to(appointmentsDlx()).with(routingKey);
    }
}
