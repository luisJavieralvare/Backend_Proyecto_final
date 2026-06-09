package backend.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "rounds")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Round {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "game_id", nullable = false)
    private Game game;

    @Column(name = "round_number", nullable = false)
    private Integer roundNumber;
}
