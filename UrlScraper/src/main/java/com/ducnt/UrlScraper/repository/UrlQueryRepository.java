package com.ducnt.UrlScraper.repository;

import com.ducnt.UrlScraper.model.UrlQuery;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;

@Repository
public class UrlQueryRepository {
    private final DynamoDbTable<UrlQuery> urlTable;

    public UrlQueryRepository(DynamoDbEnhancedClient enhancedClient) {
        this.urlTable = enhancedClient.table("LinkedinUrl", TableSchema.fromBean(UrlQuery.class));
    }

    public void save(UrlQuery urlQuery) {
        urlTable.putItem(urlQuery);
    }
}
