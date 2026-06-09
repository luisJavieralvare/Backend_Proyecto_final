package backend.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "round_scores")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class RoundScore {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "round_id", nullable = false)
    private Round round;

    @ManyToOne
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(nullable = false)
    private Integer score;
}
