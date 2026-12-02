import type { Member } from "../types";

export default function MemberAvatars({ members }: { members: Member[] }) {
  if (members.length === 0) {
    return <p className="text-sm text-emerald-100">No members yet</p>;
  }

  return (
    <div className="flex items-center -space-x-2">
      {members.slice(0, 6).map((member) => {
        const initials = member.userName
          .split(/\s+/)
          .filter(Boolean)
          .map((part) => part[0])
          .join("")
          .slice(0, 2)
          .toUpperCase();

        return (
          <span
            key={member.userId}
            title={`${member.userName} · ${member.role.toLowerCase()}`}
            aria-label={member.userName}
            className="flex h-10 w-10 items-center justify-center rounded-full border-2 border-[#174d42] bg-[#dcece1] text-xs font-bold text-[#174d42]"
          >
            {initials}
          </span>
        );
      })}
      {members.length > 6 && (
        <span className="flex h-10 w-10 items-center justify-center rounded-full border-2 border-[#174d42] bg-white text-xs font-bold text-[#174d42]">
          +{members.length - 6}
        </span>
      )}
    </div>
  );
}
