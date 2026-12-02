package ru.mirea.pethotel.backend;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.data.web.config.PageableHandlerMethodArgumentResolverCustomizer;

@EnableSpringDataWebSupport(
        pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO
)
@SpringBootApplication
public class PetHotelBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(PetHotelBackendApplication.class, args);
    }

    @Bean
    PageableHandlerMethodArgumentResolverCustomizer pagination(
            @Value("${spring.data.web.pageable.default-page-size}") int defaultSize,
            @Value("${spring.data.web.pageable.max-page-size}") int maxSize) {
        return resolver -> {
            resolver.setFallbackPageable(PageRequest.of(0, defaultSize));
            resolver.setMaxPageSize(maxSize);
        };
    }
}
