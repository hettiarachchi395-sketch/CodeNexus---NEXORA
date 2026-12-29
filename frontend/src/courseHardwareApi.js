const BASE_URL = "http://localhost:8080/api";

async function request(path, options = {}) {
  const res = await fetch(`${BASE_URL}${path}`, {
    headers: { "Content-Type": "application/json" },
    ...options,
  });
  if (!res.ok) {
    const text = await res.text();
    throw new Error(text || `Request failed: ${res.status}`);
  }
  return res.json();
}

// --- COURSES, ENROLLMENT & REVIEWS ---
export const getHomeCourses = () => request("/courses/home");

export const getAllCourses = () => request("/courses");

export const getCourseById = (courseId) => request(`/courses/${courseId}`);

export const enrollFreeCourse = (courseId, studentId) =>
  request(`/courses/${courseId}/enroll`, {
    method: "POST",
    body: JSON.stringify({ studentId }),
  });

export const getStudentEnrollments = (studentId) =>
  request(`/courses/student/${studentId}`);

export const markCourseCompleted = (courseId, studentId) =>
  request(`/courses/${courseId}/complete`, {
    method: "POST",
    body: JSON.stringify({ studentId }),
  });

export const getCourseReviews = (courseId) =>
  request(`/courses/${courseId}/reviews`);

export const submitCourseReview = (courseId, { studentId, studentName, rating, comment }) =>
  request(`/courses/${courseId}/reviews`, {
    method: "POST",
    body: JSON.stringify({ studentId, studentName, rating, comment }),
  });

// --- PREDEFINED HARDWARE KITS & ORDERS (CARD SANDBOX + COD) ---
export const getAllKits = () => request("/hardware/kits");

export const getKitByCourseId = (courseId) =>
  request(`/hardware/kits/course/${courseId}`);

export const placeHardwareOrder = (orderPayload) =>
  request("/hardware/orders", {
    method: "POST",
    body: JSON.stringify(orderPayload),
  });

export const confirmSandboxCardPayment = (trackingId, gatewayTransactionId) =>
  request(`/hardware/orders/${trackingId}/confirm-card-payment`, {
    method: "POST",
    body: JSON.stringify({ gatewayTransactionId }),
  });

export const trackOrderById = (trackingId) =>
  request(`/hardware/orders/track/${trackingId}`);

export const getStudentOrders = (studentId) =>
  request(`/hardware/orders/student/${studentId}`);

export const getAllOrdersForShop = () => request("/hardware/orders");

export const updateOrderFulfillmentStatus = (trackingId, { newStatus, fulfillmentHandler, remarks }) =>
  request(`/hardware/orders/${trackingId}/status`, {
    method: "PATCH",
    body: JSON.stringify({ newStatus, fulfillmentHandler, remarks }),
  });

export const getPayHereHash = (orderId) =>
  request("/payments/payhere/hash", {
    method: "POST",
    body: JSON.stringify({ orderId }),
  });