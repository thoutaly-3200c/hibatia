package com.collegeconnect.user;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.boot.autoconfigure.domain.EntityScan;

@SpringBootApplication
@ConfigurationPropertiesScan(basePackages = "com.collegeconnect")
@ComponentScan(basePackages = "com.collegeconnect")
@EntityScan(basePackages = "com.collegeconnect")
@EnableJpaRepositories(basePackages = "com.collegeconnect",
        excludeFilters = @ComponentScan.Filter(
                type = org.springframework.context.annotation.FilterType.ASSIGNABLE_TYPE,
                classes = {
                    com.collegeconnect.feed.repository.FeedRepository.class,
                    com.collegeconnect.notification.repository.NotificationRepository.class,
                    com.collegeconnect.user.repository.UserActivityRepository.class,
                    com.collegeconnect.discussion.repository.ChatMessageRepository.class
                }))
@EnableMongoRepositories(basePackageClasses = {
    com.collegeconnect.feed.repository.FeedRepository.class,
    com.collegeconnect.notification.repository.NotificationRepository.class,
    com.collegeconnect.user.repository.UserActivityRepository.class,
    com.collegeconnect.discussion.repository.ChatMessageRepository.class
})
@EnableJpaAuditing
@EnableCaching
@EnableAsync
public class UserServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}
