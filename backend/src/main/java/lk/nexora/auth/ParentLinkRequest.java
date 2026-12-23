package lk.nexora.auth;

import jakarta.persistence.*;

@Entity
@Table(name = "parent_link_requests")
public class ParentLinkRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parent_user_id", nullable = false)
    private UserAccount parent;

    @Column(name = "child_name", nullable = false)
    private String childName;

    @Column(nullable = false, length = 20)
    private String status;

    protected ParentLinkRequest() {
    }

    public ParentLinkRequest(UserAccount parent, String childName) {
        this.parent = parent;
        this.childName = childName;
        this.status = "PENDING";
    }
}
