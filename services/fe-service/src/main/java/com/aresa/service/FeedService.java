package com.aresa.service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

@Service
public class FeedService {

    public List<Map<String, Object>> getFeed(String userId) {
        return List.of(
                Map.of("id", "1", "title", "Chào mừng đến Aresa", "author", userId != null ? userId : "guest"),
                Map.of("id", "2", "title", "Kết nối chuyên nghiệp", "author", "system")
        );
    }
}