const BASE_URL = "/api/notifications";

// 1. Get all notifications
export async function getNotifications(studentId) {

  const response = await fetch(
    `${BASE_URL}?studentId=${studentId}`
  );

  if (!response.ok) {
    throw new Error("Failed to load notifications");
  }

  return response.json();
}


// 2. Get unread count
export async function getUnreadCount(studentId) {

  const response = await fetch(
    `${BASE_URL}/unread-count?studentId=${studentId}`
  );

  if (!response.ok) {
    throw new Error("Failed to load unread count");
  }

  return response.json();
}


// 3. Mark notification as read
export async function markNotificationAsRead(
  notificationId,
  studentId
) {

  const response = await fetch(
    `${BASE_URL}/${notificationId}/read?studentId=${studentId}`,
    {
      method: "PATCH",
    }
  );

  if (!response.ok) {
    throw new Error("Failed to update notification");
  }

  return response.json();
}


// 4. Mark all notifications as read
export async function markAllNotificationsAsRead(
  studentId
) {

  const response = await fetch(
    `${BASE_URL}/read-all?studentId=${studentId}`,
    {
      method: "PATCH",
    }
  );

  if (!response.ok) {
    throw new Error("Failed to update notifications");
  }

  return response.json();
}
