package lk.nexora.auth;

import jakarta.persistence.*;

@Entity
@Table(name = "parent_identities")
public class ParentIdentity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "parent_user_id",
            nullable = false,
            unique = true
    )
    private UserAccount parent;

    @Column(
            name = "nic_hash",
            nullable = false,
            unique = true,
            length = 64
    )
    private String nicHash;

    protected ParentIdentity() {
    }

    public ParentIdentity(
            UserAccount parent,
            String nicHash) {

        this.parent = parent;
        this.nicHash = nicHash;
    }

    public Long getId() {
        return id;
    }

    public UserAccount getParent() {
        return parent;
    }

    public String getNicHash() {
        return nicHash;
    }
}