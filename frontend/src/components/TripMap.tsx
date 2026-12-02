import { ExternalLink, MapPin } from "lucide-react";

export default function TripMap({ location }: { location: string }) {
  const mapUrl = `https://www.openstreetmap.org/search?query=${encodeURIComponent(location)}`;

  return (
    <section className="overflow-hidden rounded-2xl border border-[#dce8df] bg-white shadow-sm">
      <div className="map-surface relative flex min-h-56 items-center justify-center p-6">
        {location ? (
          <iframe
            title={`Map of ${location}`}
            src={`https://maps.google.com/maps?q=${encodeURIComponent(location)}&output=embed`}
            loading="lazy"
            referrerPolicy="no-referrer-when-downgrade"
            className="absolute inset-0 h-full min-h-56 w-full border-0"
          />
        ) : (
          <div className="map-pin-pulse flex h-14 w-14 items-center justify-center rounded-full bg-[#174d42] text-white shadow-xl">
            <MapPin size={26} />
          </div>
        )}
        <div className="absolute bottom-4 left-4 rounded-xl bg-white/95 px-4 py-3 shadow-sm">
          <p className="text-[11px] font-semibold uppercase tracking-wider text-[#75a995]">
            Trip destination
          </p>
          <p className="mt-1 font-bold text-[#193b35]">{location || "Add a destination"}</p>
        </div>
      </div>
      <div className="flex items-center justify-between gap-3 p-4">
        <p className="text-sm text-gray-500">Explore this area on the map</p>
        {location ? (
          <a
            href={mapUrl}
            target="_blank"
            rel="noreferrer"
            className="inline-flex items-center gap-2 rounded-lg bg-[#e1eee7] px-3 py-2 text-sm font-semibold text-[#174d42] hover:bg-[#d3e6db]"
          >
            Open map <ExternalLink size={15} />
          </a>
        ) : (
          <span className="text-sm text-gray-400">Location unavailable</span>
        )}
      </div>
    </section>
  );
}
