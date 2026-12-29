import React, { useState, useEffect } from "react";
import { useLocation } from "react-router-dom";
import * as Icons from "lucide-react";
import { Card, Notice, Section } from "../components/ui.jsx";
import {
  getAllOrdersForShop,
  getAllKits,
  updateOrderFulfillmentStatus,
} from "../courseHardwareApi.js";

const { Search } = Icons;
const money = (n) => "LKR " + Number(n).toLocaleString("en-LK");

const STAGES = [
  "PENDING_PAYMENT",
  "CONFIRMED",
  "PACKED",
  "DISPATCHED",
  "IN_TRANSIT",
  "DELIVERED",
];

export default function Orders() {
  const q = new URLSearchParams(useLocation().search).get("new");
  const [search, setSearch] = useState(q || "");
  const [orders, setOrders] = useState([]);
  const [kitsMap, setKitsMap] = useState({});
  const [loading, setLoading] = useState(true);
  const [statusMsg, setStatusMsg] = useState("");

  const loadData = async () => {
    setLoading(true);
    try {
      const [orderList, kitList] = await Promise.all([
        getAllOrdersForShop().catch(() => []),
        getAllKits().catch(() => []),
      ]);
      setOrders(orderList || []);
      const map = {};
      (kitList || []).forEach((k) => {
        map[k.id] = k.name;
      });
      setKitsMap(map);
    } catch (err) {
      console.error("Orders fetch error:", err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleStatusChange = async (trackingId, newStatus) => {
    try {
      const updated = await updateOrderFulfillmentStatus(trackingId, {
        newStatus,
        fulfillmentHandler: "LiveZen Hardware Shop",
        remarks: `Updated by LiveZen Hardware Shop to ${newStatus}`,
      });
      setOrders((prev) =>
        prev.map((o) => (o.trackingId === trackingId ? updated : o)),
      );
      setStatusMsg(`Order ${trackingId} updated to ${newStatus}`);
    } catch (err) {
      setStatusMsg("Status update failed: " + err.message);
    }
  };

  const match = orders.filter((o) =>
    (o.trackingId || "").toLowerCase().includes(search.toLowerCase()),
  );

  return (
    <Section
      title="Track hardware orders"
      subtitle="Search by tracking ID and view LiveZen Hardware Shop fulfillment status"
    >
      {statusMsg && <Notice>{statusMsg}</Notice>}

      <Card>
        <div className="flex items-center gap-2">
          <Search className="text-[#637aba]" />
          <input
            className="field"
            placeholder="Enter tracking ID, e.g. NXR-2026-4101"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
      </Card>

      {loading ? (
        <p className="muted py-6">Loading orders from database...</p>
      ) : (
        match.map((o) => {
          const currentIdx = STAGES.indexOf(o.orderStatus);
          return (
            <Card key={o.id || o.trackingId}>
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <h3 className="panel-title">{o.trackingId}</h3>
                  <p className="muted mt-2">
                    {kitsMap[o.kitId] || `Kit #${o.kitId}`} · Qty: {o.quantity} -{" "}
                    {money(o.totalAmount)}
                  </p>
                  <p className="mt-1 text-xs text-[#64748b]">
                    Payment: {o.paymentMethod} ({o.paymentStatus}) · Handler:{" "}
                    {o.fulfillmentHandler || "LiveZen Hardware Shop"}
                  </p>
                </div>

                <div className="flex items-center gap-2">
                  <span className="tag">{o.orderStatus}</span>
                  <select
                    className="field !w-auto !py-1.5 text-xs"
                    value={o.orderStatus}
                    onChange={(e) =>
                      handleStatusChange(o.trackingId, e.target.value)
                    }
                  >
                    {STAGES.map((st) => (
                      <option key={st} value={st}>
                        {st}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="mt-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
                {STAGES.map((s, i) => {
                  const done = currentIdx >= 0 && i <= currentIdx;
                  return (
                    <div
                      key={s}
                      className={
                        "rounded-xl p-4 text-sm " +
                        (done
                          ? "bg-[#e3f7ed] text-emerald-700"
                          : "bg-[#f2f6ff] text-[#7a8dac]")
                      }
                    >
                      {done ? "✓" : "○"} {s.replace("_", " ")}
                    </div>
                  );
                })}
              </div>

              <Notice>
                Orders are persisted in PostgreSQL and fulfilled by LiveZen Hardware Shop.
              </Notice>
            </Card>
          );
        })
      )}

      {!loading && !match.length && (
        <p className="muted py-4">No matching hardware orders found.</p>
      )}
    </Section>
  );
}
