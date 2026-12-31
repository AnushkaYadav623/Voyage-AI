import { Navigate, useParams } from "react-router-dom";

export default function Voting() {
  const { tripId } = useParams();
  return <Navigate to={`/conflicts/${tripId}`} replace />;
}
