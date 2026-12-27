package lk.nexora.model;
import jakarta.persistence.*;
@Entity @Table(name="students") public class Student {
 @Id @Column(length=100) public String id;
 @Column(nullable=false) public String name;
 protected Student(){}
 public Student(String id,String name){this.id=id;this.name=name;}
}
