package academic.model;

public class Student extends User {

    public Student() {
        super();
    }

    public Student(int userId, String username, String password, String fullName, String email) {
        super(userId, username, password, fullName, "STUDENT", email);
    }

    public Student(String username, String password, String fullName, String email) {
        super(username, password, fullName, "STUDENT", email);
    }

    @Override
    public String toString() {
        return "Student{" +
                "userId=" + getUserId() +
                ", username='" + getUsername() + '\'' +
                ", fullName='" + getFullName() + '\'' +
                ", email='" + getEmail() + '\'' +
                '}';
    }
}
