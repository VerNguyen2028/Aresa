"use client";

import { useId } from "react";
import { Plus, Trash2, X } from "lucide-react";
import { Button, Field, IconButton, TextArea } from "@/components/ui";
import {
  EXPERIENCE_OPTIONS,
  LANGUAGE_LEVELS,
  LANGUAGE_OPTIONS,
  WORK_LOCATIONS,
} from "@/lib/application-details";
import type { ApplicationDetails } from "@/types";
import "./application-info.css";

type ApplicationInfo = Omit<ApplicationDetails, "consent">;

export default function ApplicationInfoFields({
  value,
  onChange,
}: {
  value: ApplicationInfo;
  onChange: (next: ApplicationInfo) => void;
}) {
  const id = useId();
  const locationHintId = `${id}-locations`;
  const letterHintId = `${id}-letter`;

  return (
    <section className="application-info">
      <h2>Thông tin cơ bản</h2>
      <div className="application-info-basic">
        <Field
          label="Họ và tên đầy đủ"
          value={value.fullName}
          onChange={(event) =>
            onChange({ ...value, fullName: event.target.value })
          }
          autoComplete="name"
          maxLength={120}
          required
        />
        <Field
          label="Số điện thoại"
          type="tel"
          inputMode="tel"
          autoComplete="tel"
          maxLength={25}
          value={value.phone}
          onChange={(event) =>
            onChange({ ...value, phone: event.target.value })
          }
          placeholder="Nhập số điện thoại liên hệ"
          required
        />
        <div className="application-info-locations">
          <label className="field" htmlFor={`${id}-location`}>
            <span>
              Địa điểm làm việc ưa thích <b className="required">*</b>
            </span>
            <select
              id={`${id}-location`}
              value=""
              aria-required={value.preferredLocations.length === 0}
              aria-describedby={locationHintId}
              disabled={value.preferredLocations.length >= 3}
              onChange={(event) => {
                const location = event.target.value;
                if (
                  location &&
                  value.preferredLocations.length < 3 &&
                  !value.preferredLocations.includes(location)
                ) {
                  onChange({
                    ...value,
                    preferredLocations: [...value.preferredLocations, location],
                  });
                }
              }}
            >
              <option value="">
                {value.preferredLocations.length >= 3
                  ? "Đã chọn đủ 3 địa điểm"
                  : "Chọn địa điểm làm việc"}
              </option>
              {WORK_LOCATIONS.map((location) => (
                <option
                  key={location}
                  value={location}
                  disabled={value.preferredLocations.includes(location)}
                >
                  {location}
                </option>
              ))}
            </select>
          </label>
          {value.preferredLocations.length > 0 && (
            <ul className="application-info-location-list">
              {value.preferredLocations.map((location) => (
                <li key={location}>
                  <span>{location}</span>
                  <IconButton
                    type="button"
                    label={`Bỏ địa điểm ${location}`}
                    onClick={() =>
                      onChange({
                        ...value,
                        preferredLocations: value.preferredLocations.filter(
                          (item) => item !== location,
                        ),
                      })
                    }
                  >
                    <X size={15} aria-hidden="true" />
                  </IconButton>
                </li>
              ))}
            </ul>
          )}
          <p className="application-info-hint" id={locationHintId}>
            {value.preferredLocations.length}/3 địa điểm
          </p>
        </div>
        <label className="field" htmlFor={`${id}-experience`}>
          <span>
            Kinh nghiệm chuyên môn <b className="required">*</b>
          </span>
          <select
            id={`${id}-experience`}
            value={value.experience}
            onChange={(event) =>
              onChange({ ...value, experience: event.target.value })
            }
            required
          >
            <option value="">Chọn kinh nghiệm chuyên môn</option>
            {EXPERIENCE_OPTIONS.map((experience) => (
              <option key={experience} value={experience}>
                {experience}
              </option>
            ))}
          </select>
        </label>
      </div>

      <fieldset className="application-info-languages">
        <legend>
          Ngoại ngữ <b className="required">*</b>
        </legend>
        <label className="application-info-no-language">
          <input
            type="checkbox"
            checked={value.noForeignLanguages}
            onChange={(event) =>
              onChange({ ...value, noForeignLanguages: event.target.checked })
            }
          />
          <span>Không có ngoại ngữ nào</span>
        </label>
        {!value.noForeignLanguages && (
          <>
            <div className="application-info-language-list">
              {value.languages.map((entry, index) => (
                <div className="application-info-language-row" key={index}>
                  <label className="field" htmlFor={`${id}-language-${index}`}>
                    <span>Ngoại ngữ {index + 1}</span>
                    <select
                      id={`${id}-language-${index}`}
                      value={entry.language}
                      onChange={(event) =>
                        onChange({
                          ...value,
                          languages: value.languages.map((item, row) =>
                            row === index
                              ? { ...item, language: event.target.value }
                              : item,
                          ),
                        })
                      }
                      required
                    >
                      <option value="">Chọn ngoại ngữ</option>
                      {LANGUAGE_OPTIONS.map((language) => (
                        <option
                          key={language}
                          value={language}
                          disabled={value.languages.some(
                            (item, row) =>
                              row !== index && item.language === language,
                          )}
                        >
                          {language}
                        </option>
                      ))}
                    </select>
                  </label>
                  <label className="field" htmlFor={`${id}-level-${index}`}>
                    <span>Trình độ {index + 1}</span>
                    <select
                      id={`${id}-level-${index}`}
                      value={entry.level}
                      onChange={(event) =>
                        onChange({
                          ...value,
                          languages: value.languages.map((item, row) =>
                            row === index
                              ? { ...item, level: event.target.value }
                              : item,
                          ),
                        })
                      }
                      required
                    >
                      <option value="">Chọn trình độ</option>
                      {LANGUAGE_LEVELS.map((level) => (
                        <option key={level} value={level}>
                          {level}
                        </option>
                      ))}
                    </select>
                  </label>
                  <IconButton
                    type="button"
                    label={`Xóa ngoại ngữ ${index + 1}`}
                    onClick={() =>
                      onChange({
                        ...value,
                        languages: value.languages.filter(
                          (_, row) => row !== index,
                        ),
                      })
                    }
                  >
                    <Trash2 size={18} aria-hidden="true" />
                  </IconButton>
                </div>
              ))}
            </div>
            <Button
              type="button"
              variant="ghost"
              className="application-info-add-language"
              disabled={value.languages.length >= LANGUAGE_OPTIONS.length}
              onClick={() =>
                onChange({
                  ...value,
                  languages: [...value.languages, { language: "", level: "" }],
                })
              }
            >
              <Plus size={18} aria-hidden="true" /> Thêm ngôn ngữ khác
            </Button>
          </>
        )}
      </fieldset>

      <div className="application-info-letter">
        <TextArea
          label="Thư xin việc"
          value={value.coverLetter}
          onChange={(event) =>
            onChange({ ...value, coverLetter: event.target.value })
          }
          placeholder="Giới thiệu ngắn gọn về bản thân, kinh nghiệm phù hợp và lý do bạn muốn ứng tuyển."
          rows={5}
          maxLength={500}
          aria-describedby={letterHintId}
          required
        />
        <p className="application-info-hint" id={letterHintId}>
          Còn {Math.max(0, 500 - value.coverLetter.length)}/500 ký tự
        </p>
      </div>
    </section>
  );
}

export function ApplicationInfoSummary({
  details,
}: {
  details: ApplicationDetails;
}) {
  return (
    <div className="application-info-summary">
      <dl>
        <div>
          <dt>Họ và tên</dt>
          <dd>{details.fullName}</dd>
        </div>
        <div>
          <dt>Số điện thoại</dt>
          <dd>{details.phone}</dd>
        </div>
        <div>
          <dt>Địa điểm mong muốn</dt>
          <dd>{details.preferredLocations.join(", ")}</dd>
        </div>
        <div>
          <dt>Kinh nghiệm chuyên môn</dt>
          <dd>{details.experience}</dd>
        </div>
        <div>
          <dt>Ngoại ngữ</dt>
          <dd>
            {details.noForeignLanguages
              ? "Không có ngoại ngữ nào"
              : details.languages
                  .map((entry) => `${entry.language} · ${entry.level}`)
                  .join("; ")}
          </dd>
        </div>
        <div className="application-info-summary-letter">
          <dt>Thư xin việc</dt>
          <dd>{details.coverLetter}</dd>
        </div>
      </dl>
    </div>
  );
}
