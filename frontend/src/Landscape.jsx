import React from "react";
const peaks = [
  "M0 565L112 458 167 490 263 411 326 480 382 451 455 512 574 412 720 477V900H0Z",
  "M0 452L91 512 157 504 249 574 357 536 436 551 583 478 720 446V900H0Z",
  "M0 537Q124 541 233 601T455 575L720 494V900H0Z",
  "M0 563Q203 649 365 632T720 560V900H0Z",
];
function ridge(x, i) {
  return (
    638 +
    i * 62 +
    Math.sin(x / 114 + i * 1.7) * 44 +
    (i === 0 ? -40 : 5) -
    Math.max(0, x - 494) * 0.43
  );
}
export default function Landscape() {
  return (
    <svg
      className="landscape"
      viewBox="0 0 720 900"
      preserveAspectRatio="none"
      aria-hidden="true"
    >
      <defs>
        <linearGradient id="dawn" x2="0" y2="1">
          <stop stopColor="#312272" />
          <stop offset=".31" stopColor="#6954cf" />
          <stop offset=".49" stopColor="#bc9ff4" />
          <stop offset=".64" stopColor="#ffc4b9" />
        </linearGradient>
        <linearGradient id="fold">
          <stop stopColor="#cfcaff" />
          <stop offset="1" stopColor="#fff" />
        </linearGradient>
        <path
          id="pine"
          d="M0 -66L-9 -41 -5 -43 -14 -27 -8 -29 -19 -10 -12 -13 -23 0H23L12 -13 19 -10 8 -29 14 -27 5 -43 9 -41Z"
        />
      </defs>
      <rect width="720" height="900" fill="url(#dawn)" />
      {Array.from({ length: 70 }, (_, i) => (
        <circle
          key={i}
          cx={(i * 137) % 713}
          cy={(i * i * 45 + 13) % 421}
          r={(i % 4) * 0.4 + 0.4}
          fill="white"
          opacity=".48"
        />
      ))}
      <circle cx="411" cy="508" r="87" fill="#fff3df" />
      {peaks.map((d, i) => (
        <path
          key={i}
          d={d}
          fill={["#aa85da", "#9370c9", "#7b5dc2", "#634ab0"][i]}
        />
      ))}
      {["#5840a5", "#403385", "#292361", "#181743"].map((fill, i) => (
        <g fill={fill} key={i}>
          <path
            d={
              "M" +
              Array.from(
                { length: 74 },
                (_, k) => k * 10 + "," + ridge(k * 10, i),
              ).join(" L") +
              "V915H0Z"
            }
          />
          {Array.from({ length: 88 }, (_, k) => (
            <use
              key={k}
              href="#pine"
              transform={
                "translate(" +
                k * 8.5 +
                " " +
                (ridge(k * 8.5, i) + 10) +
                ") scale(" +
                (0.24 + Math.sin(k * 9.6) * 0.14) * (i + 1) +
                ")"
              }
            />
          ))}
        </g>
      ))}
      <path
        d="M-10 353C110 338 126 505 265 435C359 388 278 339 250 396C218 465 371 448 505 365"
        stroke="#ffffffc0"
        strokeDasharray="8 9"
        strokeWidth="2.5"
        fill="none"
      />
      <g transform="translate(450 299) rotate(-11 90 55)">
        <path d="M0 26L185 5 57 69Z" fill="#fff" />
        <path d="M57 69L185 5 70 119Z" fill="#9586fc" />
        <path d="M70 119L98 79 185 5Z" fill="#5648bc" />
        <path d="M70 63L185 5 137 120Z" fill="url(#fold)" />
      </g>
      <path
        d="M441 289q1 15 14 16-13 0-14 16-1-15-14-16 13-1 14-16M633 405l3 10 9 3-9 3-3 10-3-10-9-3 9-3Z"
        fill="white"
      />
    </svg>
  );
}
