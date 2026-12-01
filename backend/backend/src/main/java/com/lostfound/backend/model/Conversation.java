package com.lostfound.backend.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Document(collection = "conversations")
@CompoundIndexes({
    @CompoundIndex(name = "report_participants_idx", def = "{'reportId': 1, 'participantIds': 1}")
})
public class Conversation {

    @Id
    private String id;

    @Indexed
    private String reportId;

    private String reportTitle;
    private String reportType;
    private String reportImageUrl;

    @Indexed
    private String participantOneId;

    @Indexed
    private String participantTwoId;

    @Indexed
    private List<String> participantIds;

    private String lastMessage;
    private Date lastMessageAt;
    private String lastSenderId;

    @Builder.Default
    private int unreadCountParticipantOne = 0;

    @Builder.Default
    private int unreadCountParticipantTwo = 0;

    private String activeClaimId;

    private Date createdAt;
    private Date updatedAt;
}

