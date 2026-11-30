import {
  BrowserRouter,
  Routes,
  Route,
  Navigate,
  Outlet,
} from "react-router-dom";

import { AuthProvider, useAuth } from "./context/AuthContext";

import Home from "./pages/Home";
import Login from "./pages/Login";
import Register from "./pages/Register";
import Dashboard from "./pages/Dashboard";
import CreateTrip from "./pages/CreateTrip";
import JoinTrip from "./pages/JoinTrip";
import TripWorkspace from "./pages/TripWorkspace";
import Preferences from "./pages/Preferences";
import Recommendations from "./pages/Recommendations";
import Voting from "./pages/Voting";
import Conflicts from "./pages/Conflicts";
import Itinerary from "./pages/Itinerary";
import ModifyTrip from "./pages/ModifyTrip";
import Expenses from "./pages/Expenses";
import Notifications from "./pages/Notifications";
import Profile from "./pages/Profile";

// Temporary pages until their full implementations are added.
function Placeholder({ title }: { title: string }) {
  return (
    <div className="p-10">
      <h1 className="text-3xl font-bold">{title}</h1>
      <p className="mt-3 text-gray-500">
        This feature is under development.
      </p>
    </div>
  );
}

function ProtectedLayout() {
  const { user } = useAuth();

  return user ? <Outlet /> : <Navigate to="/login" replace />;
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
        <Route path="/preferences/:tripId" element={<Preferences />} />
        <Route path="/recommendations/:tripId" element={<Recommendations />} />
        <Route path="/voting/:tripId" element={<Voting />} />
        <Route path="/conflicts/:tripId" element={<Conflicts />} />
        <Route path="/itinerary/:tripId" element={<Itinerary />} />
        <Route path="/modify-trip/:tripId" element={<ModifyTrip />} />
        <Route path="/expenses/:tripId" element={<Expenses />} />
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