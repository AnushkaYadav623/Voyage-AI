import {
  BrowserRouter,
  Navigate,
  Routes,
  Route,
  Outlet,
  useParams,
} from "react-router-dom";

import { AuthProvider, useAuth } from "./context/AuthContext";

import Home from "./pages/Home";
import Login from "./pages/Login";
import Register from "./pages/Register";
import Dashboard from "./pages/Dashboard";
import CreateTrip from "./pages/CreateTrip";
import JoinTrip from "./pages/JoinTrip";
import TripWorkspace from "./pages/TripWorkspace";
import Recommendations from "./pages/Recommendations";
import ModifyTrip from "./pages/ModifyTrip";
import Notifications from "./pages/Notifications";
import Profile from "./pages/Profile";


function ProtectedLayout() {
  const { user } = useAuth();

  return user ? <Outlet /> : <Navigate to="/login" replace />;
}

function TripModuleRedirect({ tab }: { tab: string }) {
  const { tripId } = useParams();
  return tripId
    ? <Navigate to={`/trips/${tripId}?tab=${tab}`} replace />
    : <Navigate to="/dashboard" replace />;
}

function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<Home />} />
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />

      <Route element={<ProtectedLayout />}>
        <Route path="/dashboard" element={<Dashboard />} />

        <Route path="/create-trip" element={<CreateTrip />} />
        <Route path="/join-trip" element={<JoinTrip />} />

        <Route path="/trips/:tripId" element={<TripWorkspace />} />
        <Route path="/preferences/:tripId" element={<TripModuleRedirect tab="overview" />} />
        <Route path="/recommendations/:tripId" element={<Recommendations />} />
        <Route path="/voting/:tripId" element={<TripModuleRedirect tab="conflicts" />} />
        <Route path="/conflicts/:tripId" element={<TripModuleRedirect tab="conflicts" />} />
        <Route path="/itinerary/:tripId" element={<TripModuleRedirect tab="itinerary" />} />
        <Route path="/modify-trip/:tripId" element={<ModifyTrip />} />
        <Route path="/expenses/:tripId" element={<TripModuleRedirect tab="expenses" />} />
        <Route path="/notifications" element={<Notifications />} />
        <Route path="/profile" element={<Profile />} />
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <AppRoutes />
      </AuthProvider>
    </BrowserRouter>
  );
}