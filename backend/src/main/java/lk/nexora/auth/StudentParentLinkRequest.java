package lk.nexora.auth;

import jakarta.persistence.*;

@Entity
@Table(name = "student_parent_link_requests")
public class StudentParentLinkRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_user_id",
                nullable = false, unique = true)
    private UserAccount student;

    @Column(name = "parent_name", nullable = false)
    private String parentName;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    protected StudentParentLinkRequest() {
    }

    public StudentParentLinkRequest(
            UserAccount student, String parentName) {

        this.student = student;
        this.parentName = parentName;
    }
}
