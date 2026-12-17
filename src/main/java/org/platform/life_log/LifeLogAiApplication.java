package org.platform.life_log;

import org.springframework.boot.SpringApplication;
import org.platform.life_log.repository.MyJpaRepositoryImpl;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 15:08
 */
@SpringBootApplication
@EnableJpaRepositories(repositoryBaseClass = MyJpaRepositoryImpl.class)
public class LifeLogAiApplication {

    public static void main(String[] args) {
        SpringApplication.run(LifeLogAiApplication.class, args);
    }

}
