package com.ducnt.ProfileScraper.repository;

import com.ducnt.ProfileScraper.model.Profile;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;

import java.util.List;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ProfileRepository {
    DynamoDbTable<Profile> profileTable;

    public void save(Profile profile) {
        profileTable.putItem(profile);
    }

    public List<Profile> findAll() {
        return profileTable.scan().items().stream().collect(Collectors.toList());
    }
}
