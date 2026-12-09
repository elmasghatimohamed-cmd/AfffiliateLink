package ma.affilatelink.affiliate.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "click")
public class Click {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participation_id", nullable = false)
    private Participation participation;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "ip_hash", nullable = false, length = 64)
    private String ipHash;

    @Column(name = "billable", nullable = false)
    private boolean billable;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Click(UUID id, Participation participation, String ipHash, boolean billable) {
        this.id = id;
        this.participation = participation;
        this.ipHash = ipHash;
        this.billable = billable;
    }
}
