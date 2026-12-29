
import React, { useState, useEffect } from "react";
import { Link } from "react-router-dom";
import { Bell } from "lucide-react";
import { Card, Section } from "../components/ui.jsx";

import {
  getNotifications,
  markNotificationAsRead,
  markAllNotificationsAsRead,
} from "../services/notificationService.js";


export default function Notifications() {

  // Temporary Student ID for testing
  const studentId = 2;


  // 1. States

  const [notifications, setNotifications] = useState([]);

  const [loading, setLoading] = useState(true);

  const [error, setError] = useState("");

  const [updating, setUpdating] = useState(false);


  // 2. Fetch notifications from Backend

  useEffect(() => {

    let active = true;

    async function loadNotifications() {

      try {

        setLoading(true);
        setError("");

        const data = await getNotifications(studentId);

        if (active) {
          setNotifications(data);
        }

      } catch (err) {

        if (active) {
          setError(err.message);
        }

      } finally {

        if (active) {
          setLoading(false);
        }

      }
    }

    loadNotifications();

    return () => {
      active = false;
    };

  }, [studentId]);


  // 3. Calculate unread count

  const unreadCount = notifications.filter(
    (notification) => !notification.read
  ).length;


  // 4. Mark one notification as read

  async function markAsRead(id) {

    try {

      setUpdating(true);
      setError("");

      const updatedNotification =
        await markNotificationAsRead(id, studentId);

      setNotifications((previousNotifications) =>
        previousNotifications.map((notification) =>
          notification.id === id
            ? updatedNotification
            : notification
        )
      );

    } catch (err) {

      setError(err.message);

    } finally {

      setUpdating(false);

    }
  }


  // 5. Mark all notifications as read

  async function markAllAsRead() {

    try {

      setUpdating(true);
      setError("");

      await markAllNotificationsAsRead(studentId);

      const data = await getNotifications(studentId);

      setNotifications(data);

    } catch (err) {

      setError(err.message);

    } finally {

      setUpdating(false);

    }
  }


  // 6. User Interface

  return (

    <Section title="Assignment deadline reminders">

      {/* Loading message */}

      {loading && (
        <p className="muted">
          Loading notifications...
        </p>
      )}


      {/* Error message */}

      {error && (
        <div className="bg-red-50 text-red-600
                        p-3 rounded-md mb-4">

          {error}

        </div>
      )}


      {/* Notification count and Mark all button */}

      {!loading && (

        <div className="flex flex-wrap items-center
                        justify-between gap-3 mb-5">

          <p className="muted">
            {unreadCount} unread notifications
          </p>

          <button
            className="btn-light"
            onClick={markAllAsRead}
            disabled={unreadCount === 0 || updating}
          >
            Mark all as read
          </button>

        </div>

      )}


      {/* Empty notification message */}

      {!loading && !error && notifications.length === 0 && (

        <p className="muted">
          No notifications available.
        </p>

      )}


      {/* Notification cards */}

      <div className="grid gap-5 md:grid-cols-2">

        {notifications.map((notification) => (

          <Card key={notification.id}>

            {/* Card header */}

            <div className="flex justify-between
                            items-center mb-4">

              <Bell className="text-nblue" />

              {notification.read ? (

                <span className="text-green-600 text-xs">
                  ✓ Read
                </span>

              ) : (

                <div className="flex items-center gap-2">

                  <span className="text-blue-600
                                   text-xs font-semibold">
                    Unread
                  </span>

                  <button
                    className="text-xs text-blue-600
                               font-medium px-5 py-1
                               rounded-md hover:bg-blue-50
                               transition-colors"

                    onClick={() => markAsRead(notification.id)}

                    disabled={updating}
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

              {notification.targetUrl && (

                <Link
                  className="btn-light"
                  to={notification.targetUrl}
                >
                  Open assignment
                </Link>

              )}

            </div>

          </Card>

        ))}

      </div>

    </Section>

  );
}
