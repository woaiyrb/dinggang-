package cn.edu.hebtu.publicity;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableAsync
@EnableScheduling
@SpringBootApplication
@MapperScan("cn.edu.hebtu.publicity.mapper")
public class HebtuPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(HebtuPlatformApplication.class, args);
    }

}
