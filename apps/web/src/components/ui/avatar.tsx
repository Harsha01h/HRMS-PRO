import * as AvatarPrimitive from "@radix-ui/react-avatar";
import { getInitials, cn } from "@/lib/utils";

interface AvatarProps {
  name: string;
  src?: string | null;
  className?: string;
}

export function Avatar({ name, src, className }: AvatarProps) {
  return (
    <AvatarPrimitive.Root
      className={cn(
        "relative flex h-10 w-10 shrink-0 overflow-hidden rounded-full border border-border bg-secondary",
        className,
      )}
    >
      <AvatarPrimitive.Image className="aspect-square h-full w-full object-cover" src={src ?? undefined} alt={name} />
      <AvatarPrimitive.Fallback className="flex h-full w-full items-center justify-center text-xs font-semibold text-secondary-foreground">
        {getInitials(name)}
      </AvatarPrimitive.Fallback>
    </AvatarPrimitive.Root>
  );
}

