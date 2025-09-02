package com.ducnt.ProfileScraper.model;

import lombok.*;
import lombok.experimental.FieldDefaults;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@DynamoDbBean
@FieldDefaults(level = AccessLevel.PRIVATE)
@AllArgsConstructor
@NoArgsConstructor
@Data
public class Profile {
    @Getter(onMethod_ = {@DynamoDbPartitionKey})
    String profileUrl;
    String fullName;
    String jobQuery;
    String jobHeadLine;
    String about;
    String currentJobDuration;
    String currentCompanyName;
    String companyLinkedinWeb;
    String experiences;
}
