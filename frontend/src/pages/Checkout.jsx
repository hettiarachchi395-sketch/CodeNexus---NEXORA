import React, { useState, useEffect } from "react";
import { Link, Navigate, useNavigate, useParams } from "react-router-dom";
import * as Icons from "lucide-react";
import { Card, Notice, Section } from "../components/ui.jsx";
import {
  getCourseById,
  getKitByCourseId,
  placeHardwareOrder,
  confirmSandboxCardPayment,
} from "../courseHardwareApi.js";

const { ArrowRight } = Icons;
const money = (n) => "LKR " + Number(n).toLocaleString("en-LK");

export default function Checkout({ setOrders }) {
  const { id } = useParams();
  const nav = useNavigate();

  const [course, setCourse] = useState(null);
  const [kit, setKit] = useState(null);
  const [loading, setLoading] = useState(true);
  const [address, setAddress] = useState("123 Galle Road, Colombo");
  const [method, setMethod] = useState("CARD");
  const [step, setStep] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState("");

  const auth = JSON.parse(localStorage.getItem("nexora-demo-auth") || "null");
  const studentId = auth?.email || auth?.id || "student-demo-1";
  const studentName = auth?.name || "Student";

  useEffect(() => {
    setLoading(true);
    Promise.all([
      getCourseById(id),
      getKitByCourseId(id).catch(() => null),
    ])
      .then(([cData, kData]) => {
        setCourse(cData);
        setKit(kData);
      })
      .catch((err) => console.error("Checkout load error:", err))
      .finally(() => setLoading(false));
  }, [id]);

  if (loading) return <p className="muted p-8">Loading checkout details...</p>;
  if (!kit) return <Navigate to="/student/store" />;

  const place = async () => {
    setSubmitting(true);
    setErrorMsg("");
    try {
      let created = await placeHardwareOrder({
        studentId,
        studentName,
        kitId: kit.id,
        quantity: 1,
        paymentMethod: method,
        deliveryAddress: address,
      });

      if (method === "CARD") {
        created = await confirmSandboxCardPayment(
          created.trackingId,
          "SBX-" + Date.now(),
        );
      }

      if (setOrders) {
        setOrders((prev) => [
          ...(Array.isArray(prev) ? prev : []),
          {
            id: created.trackingId,
            course: created.courseId || id,
            kit: kit.name,
            status: created.orderStatus || "Confirmed",
            amount: created.totalAmount || kit.price,
          },
        ]);
      }

      nav("/student/orders?new=" + created.trackingId);
    } catch (err) {
      setErrorMsg(err.message || "Failed to place hardware order.");
      setStep(false);
    } finally {
      setSubmitting(false);
    }
  };

  const paymentOptions = [
    { value: "CARD", label: "Card (Sandbox payment)" },
    { value: "COD", label: "Cash on delivery" },
  ];

  const selectedLabel =
    paymentOptions.find((o) => o.value === method)?.label || method;

  return (
    <Section
      title="Hardware kit checkout"
      subtitle="LiveZen Hardware Shop fulfillment - Card & Cash on delivery"
    >
      {errorMsg && <Notice>{errorMsg}</Notice>}

      <div className="grid gap-5 xl:grid-cols-[2fr_1fr]">
        <Card>
          <h3 className="panel-title">Delivery & payment</h3>
          <div className="mt-5">
            <label className="font-semibold">
              Delivery address
              <textarea
                className="field mt-2"
                rows={3}
                value={address}
                onChange={(e) => setAddress(e.target.value)}
              />
            </label>
          </div>

          <h4 className="mt-6 font-bold">Payment method</h4>
          {paymentOptions.map((opt) => (
            <label
              className="mt-4 flex items-center gap-3 rounded-xl bg-[#f3f6ff] p-4"
              key={opt.value}
            >
              <input
                type="radio"
                checked={method === opt.value}
                onChange={() => setMethod(opt.value)}
              />
              {opt.label}
            </label>
          ))}

          <button
            className="btn mt-6"
            disabled={!address.trim()}
            onClick={() => setStep(true)}
          >
            Review & confirm order <ArrowRight size={16} />
          </button>
        </Card>

        <Card>
          <h3 className="panel-title">Order summary</h3>
          <p className="mt-5 font-bold">{kit.name}</p>
          <p className="muted mt-1 text-sm">{kit.componentsSummary}</p>
          <p className="muted mt-2">Course: {course?.name || id}</p>
          <p className="mt-5 text-2xl font-extrabold text-nblue">
            {money(kit.price)}
          </p>
          <Notice>
            Sandbox card mode is enabled for testing. No real card details are charged.
          </Notice>
        </Card>
      </div>

      {step && (
        <div className="fixed inset-0 z-[80] grid place-items-center bg-[#152443]/60 p-4">
          <Card className="max-w-lg">
            <h3 className="panel-title">Confirm hardware order</h3>
            <p className="muted mt-4">
              {kit.name} - {money(kit.price)}
            </p>
            <p className="muted mt-2">Payment: {selectedLabel}</p>
            <p className="muted mt-1 text-sm">Fulfilled by: LiveZen Hardware Shop</p>
            <div className="mt-5 flex gap-2">
              <button
                className="btn-light"
                disabled={submitting}
                onClick={() => setStep(false)}
              >
                Back
              </button>
              <button
                className="btn"
                disabled={submitting}
                onClick={place}
              >
                {submitting ? "Processing..." : "Place order"}
              </button>
            </div>
          </Card>
        </div>
      )}
    </Section>
  );
}
