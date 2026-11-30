package com.tripsync.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * PollOption Entity — represents one option in a poll.
 *
 * Example: If the poll asks "Which destination?", options could be
 * "Goa", "Manali", "Jaipur".
 */
@Entity
@Table(name = "poll_options")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PollOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "poll_id", nullable = false)
    private Poll poll;

    @Column(name = "option_text", nullable = false, length = 500)
    private String optionText;

    @Column(name = "vote_count")
    @Builder.Default
    private Integer voteCount = 0;
}
