
import { Link } from "react-router-dom";
import { Bell } from "lucide-react";
import { Card, Section } from "../components/ui.jsx";
import React, { useState, useEffect } from "react";

export default function Notifications() {

  // 1. Notification state
  const [notifications, setNotifications] =
    useState([]);

  useEffect(() => {
    // Fetch notifications from the backend API
    fetch("/api/notifications")
      .then((response) => {
            if (!response.ok) {
                throw new Error("Failed to load notifications");
            }
            return response.json();
          })
      .then((data) => {
        setNotifications(data);
      })
      .catch((error) => {
        console.error("Error fetching notifications:", error);
      });
  }, []);

  // 2. Calculate unread count
  const unreadCount = notifications.filter(
    (notification) => !notification.isRead
  ).length;

  // 3. Mark one notification as read
  const markAsRead = (id) => {
    setNotifications((previousNotifications) =>
      previousNotifications.map((notification) =>
        notification.id === id
          ? { ...notification, isRead: true }
          : notification
      )
    );
  };

  // 4. Mark all notifications as read
  const markAllAsRead = () => {
    setNotifications((previousNotifications) =>
      previousNotifications.map((notification) => ({
        ...notification,
        isRead: true
      }))
    );
  };

  return (
    <Section title="Assignment deadline reminders">

      {/* Notification count and Mark all button */}

      <div className="flex flex-wrap items-center justify-between gap-3 mb-5">

        <p className="muted">
          {unreadCount} unread notifications
        </p>

        <button
          className="btn-light"
          onClick={markAllAsRead}
          disabled={unreadCount === 0}
        >
          Mark all as read
        </button>

      </div>

      {/* Notification cards */}

      <div className="grid gap-5 md:grid-cols-2">

        {notifications.map((notification) => (

          <Card key={notification.id}>

            {/* Card header */}

            <div className="flex justify-between items-center mb-4">

              <Bell className="text-nblue" />

              {notification.isRead ? (

                <span className="text-green-600 text-xs">
                  ✓ Read
                </span>

              ) : (

                <div className="flex items-center gap-2">

                  <span className="text-blue-600 text-xs font-semibold">
                    Unread
                  </span>

                  <button
                    className="text-xs text-blue-600 font-medium
                               px-5 py-1 rounded-md
                               hover:bg-blue-50 transition-colors"
                    onClick={() => markAsRead(notification.id)}
                  >
                    ✓ Mark as read
                  </button>

                </div>

              )}

            </div>

            {/* Notification title */}

            <h3 className="panel-title">
              {notification.title}
            </h3>

            {/* Notification message */}

            <p className="muted my-3">
              {notification.message}
            </p>

            {/* Notification created time */}

            <p className="muted my-3">
              {new Date(notification.createdAt).toLocaleString()}
            </p>

            {/* Open assignment button */}

            <div className="flex flex-wrap gap-3">

              <Link
                className="btn-light"
                to={"/student/assignments/" + notification.assignmentId}
                onClick={() => markAsRead(notification.id)}
              >
                Open assignment
              </Link>

            </div>

          </Card>

        ))}

      </div>

    </Section>
  );
}
