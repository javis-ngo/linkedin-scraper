package com.ducnt.UrlScraper.repository;

import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class DynamoDBInitializer {
    DynamoDbClient dynamoDbClient;

    @PostConstruct
    public void init() {
        createTable();
    }

    private void createTable() {
        try {
            CreateTableRequest request = CreateTableRequest.builder()
                    .tableName("LinkedinUrl")
                    .keySchema(KeySchemaElement.builder()
                            .attributeName("url")
                            .keyType(KeyType.HASH)
                            .build())
                    .attributeDefinitions(AttributeDefinition.builder()
                            .attributeName("url")
                            .attributeType(ScalarAttributeType.S)
                            .build())
                    .provisionedThroughput(ProvisionedThroughput.builder()
                            .readCapacityUnits(5L)
                            .writeCapacityUnits(5L)
                            .build())
                    .build();

            dynamoDbClient.createTable(request);
            System.out.println("Table LinkedinUrl created successfully!");
        } catch (DynamoDbException e) {
            System.err.println("Error creating table: " + e.getMessage());
        }
    }
}
