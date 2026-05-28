package com.resumelearn.urlshortener.repository;

import com.resumelearn.urlshortener.domain.UrlAnalyticsDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface UrlAnalyticsRepository extends MongoRepository<UrlAnalyticsDocument, String> {

    Optional<UrlAnalyticsDocument> findByShortCode(String shortCode);
}
