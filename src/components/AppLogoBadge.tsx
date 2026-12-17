import React from 'react';
import { Globe, Star } from 'lucide-react';
import { LauncherIconVariant } from '../types/seitenwelt';
import { CloverIcon } from './CloverIcon';

interface AppLogoBadgeProps {
  variant: LauncherIconVariant;
  customLogoDataUrl?: string | null;
  className?: string;
}

export function AppLogoBadge({
  variant,
  customLogoDataUrl,
  className = 'h-11 w-11 rounded-2xl'
}: AppLogoBadgeProps) {
  if (customLogoDataUrl) {
    return (
      <div className={`overflow-hidden ${className}`}>
        <img
          src={customLogoDataUrl}
          alt="Eigenes App-Logo"
          className="h-full w-full object-cover"
        />
      </div>
    );
  }

  if (variant === 'emerald') {
    return (
      <div
        className={`flex items-center justify-center overflow-hidden bg-[#065F46] text-white ${className}`}
      >
        <CloverIcon className="h-[62%] w-[62%]" />
      </div>
    );
  }

  if (variant === 'gold') {
    return (
      <div
        className={`flex items-center justify-center overflow-hidden bg-[#78350F] text-[#FDE68A] ${className}`}
      >
        <Star className="h-[58%] w-[58%] fill-[#F59E0B] text-[#FDE68A]" />
      </div>
    );
  }

  if (variant === 'crimson') {
    return (
      <div
        className={`flex items-center justify-center overflow-hidden bg-[#881337] text-[#FBCFE8] ${className}`}
      >
        <Globe className="h-[58%] w-[58%]" />
      </div>
    );
  }

  return (
    <div className={`overflow-hidden bg-[#132B52] ${className}`}>
      <img
        src="/images/app_icon_art.png"
        alt="Thomas Ob."
        className="h-full w-full object-cover"
      />
    </div>
  );
}
