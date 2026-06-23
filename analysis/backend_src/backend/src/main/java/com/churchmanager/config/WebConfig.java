package com.churchmanager.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.upload.dir:uploads/photos}")
    private String uploadDir;

    @Value("${app.upload.attachment-dir:uploads/attachments}")
    private String attachmentDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String photoPath = Paths.get(uploadDir).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/uploads/photos/**")
                .addResourceLocations(photoPath);

        String attachmentPath = Paths.get(attachmentDir).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/uploads/attachments/**")
                .addResourceLocations(attachmentPath);
    }
}
