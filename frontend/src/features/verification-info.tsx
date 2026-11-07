"use client";

import { Field, TextArea } from "@/components/ui";
import type { CompanyVerificationInfo } from "@/types";
import "./verification-info.css";

export function VerificationInfoFields({
  value,
  onChange,
  disabled = false,
}: {
  value: CompanyVerificationInfo;
  onChange: (next: CompanyVerificationInfo) => void;
  disabled?: boolean;
}) {
  const update = (key: keyof CompanyVerificationInfo, text: string) =>
    onChange({ ...value, [key]: text });
  return (
    <div className="verification-info-fields">
      <fieldset disabled={disabled}>
        <legend>Thông tin pháp lý</legend>
        <div className="verification-field-grid">
          <Field
            label="Tên pháp lý doanh nghiệp"
            value={value.legalName}
            onChange={(e) => update("legalName", e.target.value)}
            autoComplete="organization"
            maxLength={200}
            required
          />
          <Field
            label="Mã số thuế"
            value={value.taxId}
            onChange={(e) => update("taxId", e.target.value)}
            inputMode="numeric"
            pattern="[0-9]{10,13}"
            maxLength={13}
            hint="Gồm 10–13 chữ số."
            required
          />
          <Field
            label="Địa chỉ trụ sở"
            value={value.registeredAddress}
            onChange={(e) => update("registeredAddress", e.target.value)}
            autoComplete="street-address"
            maxLength={500}
            required
          />
          <Field
            label="Tỉnh/Thành phố"
            value={value.province}
            onChange={(e) => update("province", e.target.value)}
            autoComplete="address-level1"
            maxLength={120}
            required
          />
          <Field
            label="Ngành nghề hoạt động"
            value={value.industry}
            onChange={(e) => update("industry", e.target.value)}
            maxLength={160}
            required
          />
        </div>
      </fieldset>
      <fieldset disabled={disabled}>
        <legend>Thông tin liên hệ</legend>
        <div className="verification-field-grid">
          <Field
            label="Email liên hệ"
            type="email"
            value={value.contactEmail}
            onChange={(e) => update("contactEmail", e.target.value)}
            autoComplete="email"
            maxLength={254}
            required
          />
          <Field
            label="Số điện thoại liên hệ"
            type="tel"
            value={value.contactPhone}
            onChange={(e) => update("contactPhone", e.target.value)}
            autoComplete="tel"
            maxLength={24}
            required
          />
        </div>
      </fieldset>
      <fieldset disabled={disabled}>
        <legend>
          Thông tin bổ sung <small>Không bắt buộc</small>
        </legend>
        <div className="verification-field-grid">
          <Field
            label="Quy mô doanh nghiệp"
            value={value.companySize}
            onChange={(e) => update("companySize", e.target.value)}
            placeholder="Ví dụ: 11–50 nhân viên"
            maxLength={80}
          />
          <Field
            label="Website"
            type="url"
            value={value.website}
            onChange={(e) => update("website", e.target.value)}
            placeholder="https://congty.vn"
            maxLength={2048}
          />
        </div>
        <TextArea
          label="Giới thiệu doanh nghiệp"
          value={value.description}
          onChange={(e) => update("description", e.target.value)}
          rows={4}
          maxLength={5000}
        />
      </fieldset>
    </div>
  );
}

export function VerificationInfoDetails({
  info,
  legalName,
  taxId,
}: {
  info?: Partial<CompanyVerificationInfo>;
  legalName?: string;
  taxId?: string;
}) {
  const text = (key: keyof CompanyVerificationInfo, fallback?: string) => {
    const value = info?.[key];
    return typeof value === "string" && value.trim()
      ? value
      : fallback?.trim() || "Chưa cung cấp";
  };
  const sections = [
    {
      title: "Thông tin pháp lý",
      fields: [
        ["Tên pháp lý doanh nghiệp", text("legalName", legalName)],
        ["Mã số thuế", text("taxId", taxId)],
        ["Địa chỉ trụ sở", text("registeredAddress")],
        ["Tỉnh/Thành phố", text("province")],
        ["Ngành nghề hoạt động", text("industry")],
      ],
    },
    {
      title: "Thông tin liên hệ",
      fields: [
        ["Email liên hệ", text("contactEmail")],
        ["Số điện thoại liên hệ", text("contactPhone")],
      ],
    },
    {
      title: "Thông tin bổ sung",
      fields: [
        ["Quy mô doanh nghiệp", text("companySize")],
        ["Website", text("website")],
        [
          "Logo doanh nghiệp",
          text(
            "logoFileName",
            typeof info?.logoFileId === "string" && info.logoFileId
              ? `Mã tệp: ${info.logoFileId}`
              : undefined,
          ),
        ],
        ["Giới thiệu doanh nghiệp", text("description")],
      ],
    },
  ];
  return (
    <div className="verification-info-details">
      {sections.map((section) => (
        <section key={section.title} aria-label={section.title}>
          <h3>{section.title}</h3>
          <dl>
            {section.fields.map(([label, value]) => (
              <div key={label}>
                <dt>{label}</dt>
                <dd>{value}</dd>
              </div>
            ))}
          </dl>
        </section>
      ))}
    </div>
  );
}
