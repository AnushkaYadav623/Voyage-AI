package com.tripsync.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AIConflictRequest {
    @JsonProperty("trip_id")
    private String tripId;
    @JsonProperty("group_size")
    private Integer groupSize;
    private String currency;
    private List<Conflict> conflicts;
    @JsonProperty("group_preferences_summary")
    private String groupPreferencesSummary;
    private List<String> constraints;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Conflict {
        @JsonProperty("conflict_id")
        private String conflictId;
        private String category;
        private String description;
        private List<Member> members;
        private String severity;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Member {
        @JsonProperty("member_id")
        private String memberId;
        private String preference;
        private String details;
    }
}
