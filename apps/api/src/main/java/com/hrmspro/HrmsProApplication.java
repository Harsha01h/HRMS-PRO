package com.hrmspro;

import com.hrmspro.modules.attendance.config.AttendanceProperties;
import com.hrmspro.modules.documents.config.DocumentsProperties;
import com.hrmspro.modules.helpdesk.config.HelpdeskProperties;
import com.hrmspro.modules.leave.config.LeaveProperties;
import com.hrmspro.modules.payroll.config.PayrollProperties;
import com.hrmspro.modules.recruitment.config.RecruitmentProperties;
import com.hrmspro.shared.config.CorsProperties;
import com.hrmspro.shared.security.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

@SpringBootApplication
@EnableScheduling
@EnableMethodSecurity
@EnableConfigurationProperties({
    CorsProperties.class,
    JwtProperties.class,
    AttendanceProperties.class,
    LeaveProperties.class,
    PayrollProperties.class,
    RecruitmentProperties.class,
    DocumentsProperties.class,
    HelpdeskProperties.class
})
public class HrmsProApplication {

    public static void main(String[] args) {
        SpringApplication.run(HrmsProApplication.class, args);
    }
}

