package academic.model;


public class Instructor extends User {

    public Instructor() {
        super();
    }

    public Instructor(int userId, String username, String password, String fullName, String email) {
        super(userId, username, password, fullName, "INSTRUCTOR", email);
    }

    public Instructor(String username, String password, String fullName, String email) {
        super(username, password, fullName, "INSTRUCTOR", email);
    }

    @Override
    public String toString() {
        return "Instructor{" +
                "userId=" + getUserId() +
                ", username='" + getUsername() + '\'' +
                ", fullName='" + getFullName() + '\'' +
                ", email='" + getEmail() + '\'' +
                '}';
    }
}
