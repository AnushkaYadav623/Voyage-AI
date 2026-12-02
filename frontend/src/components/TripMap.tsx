import { ExternalLink, MapPin, Route } from "lucide-react";

export interface RouteStop {
  label: string;
  location: string;
  dayNumber?: number;
}

export default function TripMap({
  location,
  routeStops = [],
}: {
  location: string;
  routeStops?: RouteStop[];
}) {
  const validStops = routeStops.filter((stop) => stop.location.trim());
  const routeLocations = [location, ...validStops.map((stop) => stop.location)]
    .map((place) => place.trim())
    .filter((place, index, places) =>
      Boolean(place) && places.findIndex((candidate) => candidate.toLowerCase() === place.toLowerCase()) === index
    );
  const hasRoute = routeLocations.length > 1;
  const embeddedMapUrl = hasRoute
    ? `https://maps.google.com/maps?saddr=${encodeURIComponent(routeLocations[0])}&daddr=${encodeURIComponent(routeLocations.slice(1).join(" to:"))}&output=embed`
    : `https://maps.google.com/maps?q=${encodeURIComponent(location)}&output=embed`;
  const googleMapsUrl = hasRoute
    ? `https://www.google.com/maps/dir/?api=1&origin=${encodeURIComponent(routeLocations[0])}&destination=${encodeURIComponent(routeLocations[routeLocations.length - 1])}${routeLocations.length > 2 ? `&waypoints=${encodeURIComponent(routeLocations.slice(1, -1).join("|"))}` : ""}`
    : `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(location)}`;

  return (
    <section className="map-card">
      <div className="map-frame">
        {location ? (
          <iframe
            title={hasRoute ? `Interactive route map for ${location}` : `Interactive map of ${location}`}
            src={embeddedMapUrl}
            loading="lazy"
            referrerPolicy="no-referrer-when-downgrade"
            allowFullScreen
            className="absolute inset-0 h-full w-full border-0"
          />
        ) : (
          <div className="map-empty">
            <MapPin size={28} />
            <p>Add a destination to preview its map.</p>
          </div>
        )}
        {location && (
          <div className="map-location-label">
            <span className="map-location-icon"><MapPin size={15} /></span>
            <span><span className="block text-[10px] font-bold uppercase tracking-wider text-[#688276]">Trip destination</span><strong>{location}</strong></span>
          </div>
        )}
        {hasRoute && <span className="map-route-label"><Route size={14} />{validStops.length} itinerary stops</span>}
      </div>
      {validStops.length > 0 && (
        <div className="map-route-preview">
          <div className="flex items-center justify-between gap-3">
            <h3 className="flex items-center gap-2 text-sm font-bold text-[#193b35]"><Route size={16} className="text-[#174d42]" />Route preview</h3>
            <span className="text-xs text-gray-500">{validStops.length} stops</span>
          </div>
          <ol className="map-stop-list">
            {validStops.slice(0, 6).map((stop, index) => (
              <li key={`${stop.dayNumber ?? "stop"}-${stop.label}-${index}`}>
                <span className="map-stop-number">{index + 1}</span>
                <span className="min-w-0"><strong>{stop.label}</strong><small>{stop.dayNumber ? `Day ${stop.dayNumber} · ` : ""}{stop.location}</small></span>
              </li>
            ))}
          </ol>
          {validStops.length > 6 && <p className="mt-2 text-xs text-gray-500">+{validStops.length - 6} more stops in the itinerary</p>}
        </div>
      )}
      <div className="map-footer">
        <p className="text-sm text-gray-500">{hasRoute ? "Pan and zoom to explore your planned route." : "Pan and zoom to explore the destination."}</p>
        {location ? (
          <a
            href={googleMapsUrl}
            target="_blank"
            rel="noreferrer"
            className="inline-flex shrink-0 items-center gap-2 rounded-lg bg-[#e1eee7] px-3 py-2 text-sm font-semibold text-[#174d42] transition hover:bg-[#d3e6db]"
          >
            Open in Google Maps <ExternalLink size={15} />
          </a>
        ) : (
          <span className="text-sm text-gray-400">Location unavailable</span>
        )}
      </div>
    </section>
  );
}
