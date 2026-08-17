package com.clouddisk;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.clouddisk.mapper")
public class CloudDiskApplication {
    public static void main(String[] args) {
        SpringApplication.run(CloudDiskApplication.class, args);
        System.out.println("========================================");
        System.out.println("  云盘系统启动成功！");
        System.out.println("  后端地址: http://localhost:8089/cloud-disk");
        System.out.println("  前端地址: http://localhost:8081");
        System.out.println("========================================");
    }
}
