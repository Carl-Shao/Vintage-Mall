package cn.vintage.order.mapper.po;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "review", uniqueConstraints = @UniqueConstraint(
        name = "uk_order_reviewer_role", columnNames = {"order_id", "reviewer_role"}))
@Getter
@Setter
public class ReviewPo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private OrderPo order;

    @Column(name = "reviewer_role", nullable = false)
    private byte reviewerRole;
    @Column(nullable = false)
    private byte rating;
    @Column(length = 1000)
    private String content;
    private boolean deleted;
    private Long creatorId;
    private String creatorName;
    private Long modifierId;
    private String modifierName;
    private Instant gmtCreate;
    private Instant gmtModified;
}
