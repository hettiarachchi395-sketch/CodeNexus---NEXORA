package lk.nexora.classroom;

/**
 * The only place the live classroom asks "who is using the app?".
 * When real login is ready, replace the demo and no-login versions with one that reads it.
 */
public interface ClassroomUserProvider {
    ClassroomUser get();
}
