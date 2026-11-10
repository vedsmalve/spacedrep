import React from 'react';
import { ShowcaseDeviceForm } from '../data/showcase';

interface DeviceFrameProps {
  src: string;
  alt: string;
  formFactor: ShowcaseDeviceForm;
  eager?: boolean;
  caption?: string;
}

export const DeviceFrame: React.FC<DeviceFrameProps> = ({
  src,
  alt,
  formFactor,
  eager = false,
  caption,
}) => {
  if (formFactor === 'phone') {
    return (
      <figure className="mx-auto flex w-full max-w-[280px] flex-col items-center sm:max-w-[300px]">
        <div className="relative w-full overflow-hidden rounded-[2.25rem] border-[6px] border-slate-900 bg-slate-950 shadow-2xl ring-1 ring-slate-900/15 dark:border-slate-700 dark:ring-white/10">
          <img
            src={src}
            alt={alt}
            loading={eager ? 'eager' : 'lazy'}
            decoding={eager ? 'sync' : 'async'}
            className="block h-auto w-full object-contain"
          />
        </div>
        {caption && (
          <figcaption className="mt-3 text-center text-xs font-medium text-slate-500 dark:text-slate-400">
            {caption}
          </figcaption>
        )}
      </figure>
    );
  }

  if (formFactor === 'foldable') {
    return (
      <figure className="mx-auto flex w-full max-w-[520px] flex-col items-center">
        <div className="relative w-full overflow-hidden rounded-3xl border-[6px] border-slate-900 bg-slate-950 shadow-2xl ring-1 ring-slate-900/15 dark:border-slate-700 dark:ring-white/10">
          <div
            aria-hidden="true"
            className="pointer-events-none absolute inset-y-0 left-[51.5%] z-10 w-[2px] -translate-x-1/2 bg-gradient-to-b from-sky-400/20 via-indigo-400/45 to-sky-400/20"
          />
          <img
            src={src}
            alt={alt}
            loading={eager ? 'eager' : 'lazy'}
            decoding={eager ? 'sync' : 'async'}
            className="block h-auto w-full object-contain"
          />
        </div>
        {caption && (
          <figcaption className="mt-3 text-center text-xs font-medium text-slate-500 dark:text-slate-400">
            {caption}
          </figcaption>
        )}
      </figure>
    );
  }

  return (
    <figure className="mx-auto flex w-full max-w-[680px] flex-col items-center">
      <div className="relative w-full overflow-hidden rounded-2xl border-[5px] border-slate-900 bg-slate-950 shadow-2xl ring-1 ring-slate-900/15 dark:border-slate-700 dark:ring-white/10">
        <img
          src={src}
          alt={alt}
          loading={eager ? 'eager' : 'lazy'}
          decoding={eager ? 'sync' : 'async'}
          className="block h-auto w-full object-contain"
        />
      </div>
      {caption && (
        <figcaption className="mt-3 text-center text-xs font-medium text-slate-500 dark:text-slate-400">
          {caption}
        </figcaption>
      )}
    </figure>
  );
};
