package com.campus.notice;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 智慧校园大屏协同通知系统 (CampusNotice SaaS) - 后端核心启动类
 */
@SpringBootApplication
@EnableScheduling
@MapperScan("com.campus.notice.mapper")
public class CampusNoticeApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusNoticeApplication.class, args);
        System.out.println("==========================================================");
        System.out.println("智慧校园大屏协同通知系统 (CampusNotice SaaS) 核心服务已成功启动！");
        System.out.println("HTTP 服务端口: 8080");
        System.out.println("WebSocket 端点: ws://localhost:8080/ws/device");
        System.out.println("==========================================================");
    }
}
