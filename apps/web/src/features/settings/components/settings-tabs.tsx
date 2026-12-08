import { useEffect, useState } from "react";
import {
  Archive,
  Bell,
  Building2,
  Calendar,
  ExternalLink,
  History,
  KeyRound,
  Plus,
  RotateCcw,
  Shield,
  Users,
} from "lucide-react";
import { useTheme } from "next-themes";
import { useNavigate } from "react-router-dom";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { ConfirmationDialog } from "@/components/ui/confirmation-dialog";
import { EmptyState } from "@/components/ui/empty-state";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Loader } from "@/components/ui/loader";
import {
  Modal,
  ModalContent,
  ModalDescription,
  ModalHeader,
  ModalTitle,
} from "@/components/ui/modal";
import { Pagination } from "@/components/ui/pagination";
import { extractApiError } from "@/features/departments/lib/api-error";
import type {
  AccountStatus,
  AdminUserItem,
  HolidayItem,
  HolidayType,
  SettingsWorkspace,
  ThemePreference,
  UserRole,
} from "@/types/settings";
import {
  useAdminUsersQuery,
  useArchiveHolidayMutation,
  useCreateHolidayMutation,
  useHolidaysQuery,
  useInitiatePasswordResetMutation,
  useRestoreHolidayMutation,
  useSettingsAuditQuery,
  useUpdateCompanyProfileMutation,
  useUpdateGeneralPreferencesMutation,
  useUpdateHolidayMutation,
  useUpdatePersonalPreferencesMutation,
  useUpdateUserRoleMutation,
  useUpdateUserStatusMutation,
} from "../hooks/use-settings";

export function OrganizationAndGeneralTab({ workspace }: { workspace: SettingsWorkspace }) {
  const org = workspace.organization;
  const canEdit = workspace.canManageCompanyAndGeneral;

  const [companyName, setCompanyName] = useState(org.companyName);
  const [logoUrl, setLogoUrl] = useState(org.logoUrl ?? "");
  const [contactEmail, setContactEmail] = useState(org.contactEmail ?? "");
  const [contactPhone, setContactPhone] = useState(org.contactPhone ?? "");
  const [website, setWebsite] = useState(org.website ?? "");
  const [address, setAddress] = useState(org.address ?? "");

  const [timezone, setTimezone] = useState(org.timezone);
  const [currencyCode, setCurrencyCode] = useState(org.currencyCode);
  const [dateFormat, setDateFormat] = useState(org.dateFormat);
  const [fyMonth, setFyMonth] = useState(org.financialYearStartMonth);
  const [excludeHolidays, setExcludeHolidays] = useState(org.excludeHolidaysFromLeave);

  useEffect(() => {
    setCompanyName(org.companyName);
    setLogoUrl(org.logoUrl ?? "");
    setContactEmail(org.contactEmail ?? "");
    setContactPhone(org.contactPhone ?? "");
    setWebsite(org.website ?? "");
    setAddress(org.address ?? "");
    setTimezone(org.timezone);
    setCurrencyCode(org.currencyCode);
    setDateFormat(org.dateFormat);
    setFyMonth(org.financialYearStartMonth);
    setExcludeHolidays(org.excludeHolidaysFromLeave);
  }, [org]);

  const companyMut = useUpdateCompanyProfileMutation();
  const generalMut = useUpdateGeneralPreferencesMutation();

  const saveCompany = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await companyMut.mutateAsync({
        companyName: companyName.trim(),
        logoUrl: logoUrl.trim() || undefined,
        contactEmail: contactEmail.trim() || undefined,
        contactPhone: contactPhone.trim() || undefined,
        website: website.trim() || undefined,
        address: address.trim() || undefined,
      });
      toast.success("Company profile saved and audited");
    } catch (err) {
      toast.error(extractApiError(err, "Failed to update company profile").message);
    }
  };

  const saveGeneral = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await generalMut.mutateAsync({
        timezone: timezone.trim(),
        currencyCode: currencyCode.trim().toUpperCase(),
        dateFormat,
        financialYearStartMonth: Number(fyMonth),
        excludeHolidaysFromLeave: excludeHolidays,
      });
      toast.success("General preferences saved cleanly (historical records preserved)");
    } catch (err) {
      toast.error(extractApiError(err, "Failed to update general preferences").message);
    }
  };

  return (
    <div className="grid gap-6 lg:grid-cols-2">
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <Building2 className="h-4 w-4 text-primary" /> Company Profile
          </CardTitle>
          <CardDescription className="text-xs">
            Organization identity displayed across payslips, official documents, and offers.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={saveCompany} className="space-y-3 text-xs">
            <div className="space-y-1">
              <Label>Company Name</Label>
              <Input
                value={companyName}
                onChange={(e) => setCompanyName(e.target.value)}
                disabled={!canEdit}
                required
              />
            </div>
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1">
                <Label>Contact Email</Label>
                <Input
                  type="email"
                  value={contactEmail}
                  onChange={(e) => setContactEmail(e.target.value)}
                  disabled={!canEdit}
                />
              </div>
              <div className="space-y-1">
                <Label>Contact Phone</Label>
                <Input
                  value={contactPhone}
                  onChange={(e) => setContactPhone(e.target.value)}
                  disabled={!canEdit}
                />
              </div>
            </div>
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1">
                <Label>Logo URL</Label>
                <Input
                  value={logoUrl}
                  onChange={(e) => setLogoUrl(e.target.value)}
                  placeholder="https://... or /logo.png"
                  disabled={!canEdit}
                />
              </div>
              <div className="space-y-1">
                <Label>Website</Label>
                <Input
                  value={website}
                  onChange={(e) => setWebsite(e.target.value)}
                  disabled={!canEdit}
                />
              </div>
            </div>
            <div className="space-y-1">
              <Label>Registered Address</Label>
              <Input
                value={address}
                onChange={(e) => setAddress(e.target.value)}
                disabled={!canEdit}
              />
            </div>
            {canEdit && (
              <Button type="submit" disabled={companyMut.isPending}>
                {companyMut.isPending ? "Saving..." : "Save Company Profile"}
              </Button>
            )}
          </form>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">General Regional & Calendar Preferences</CardTitle>
          <CardDescription className="text-xs">
            Forward-looking regional defaults. Updates preserve finalized payroll & historical records.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={saveGeneral} className="space-y-3 text-xs">
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1">
                <Label>IANA Timezone</Label>
                <Input
                  value={timezone}
                  onChange={(e) => setTimezone(e.target.value)}
                  disabled={!canEdit}
                  required
                />
              </div>
              <div className="space-y-1">
                <Label>Default Currency Code</Label>
                <Input
                  value={currencyCode}
                  onChange={(e) => setCurrencyCode(e.target.value.toUpperCase())}
                  maxLength={8}
                  disabled={!canEdit}
                  required
                />
              </div>
            </div>
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1">
                <Label>Date Display Format</Label>
                <select
                  className="h-9 w-full rounded-md border bg-background px-2"
                  value={dateFormat}
                  onChange={(e) => setDateFormat(e.target.value)}
                  disabled={!canEdit}
                >
                  <option value="dd MMM yyyy">dd MMM yyyy</option>
                  <option value="yyyy-MM-dd">yyyy-MM-dd</option>
                  <option value="dd/MM/yyyy">dd/MM/yyyy</option>
                  <option value="MM/dd/yyyy">MM/dd/yyyy</option>
                </select>
              </div>
              <div className="space-y-1">
                <Label>Financial Year Start Month</Label>
                <select
                  className="h-9 w-full rounded-md border bg-background px-2"
                  value={fyMonth}
                  onChange={(e) => setFyMonth(Number(e.target.value))}
                  disabled={!canEdit}
                >
                  <option value={1}>January (Jan – Dec)</option>
                  <option value={4}>April (Apr – Mar)</option>
                  <option value={7}>July (Jul – Jun)</option>
                  <option value={10}>October (Oct – Sep)</option>
                </select>
              </div>
            </div>
            <label className="flex items-center gap-2 pt-1">
              <input
                type="checkbox"
                checked={excludeHolidays}
                onChange={(e) => setExcludeHolidays(e.target.checked)}
                disabled={!canEdit}
              />
              Exclude public non-optional holidays when computing new leave request days
            </label>
            {canEdit && (
              <Button type="submit" disabled={generalMut.isPending}>
                {generalMut.isPending ? "Saving..." : "Save General Preferences"}
              </Button>
            )}
          </form>
        </CardContent>
      </Card>
    </div>
  );
}

export function HolidayCalendarTab({ canManage }: { canManage: boolean }) {
  const [year, setYear] = useState<string>(String(new Date().getFullYear()));
  const [type, setType] = useState<HolidayType | "">("");
  const [includeArchived, setIncludeArchived] = useState(false);
  const [search, setSearch] = useState("");
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<HolidayItem | null>(null);

  const [name, setName] = useState("");
  const [holidayDate, setHolidayDate] = useState("");
  const [holidayType, setHolidayType] = useState<HolidayType>("NATIONAL");
  const [description, setDescription] = useState("");
  const [optionalHoliday, setOptionalHoliday] = useState(false);

  const query = useHolidaysQuery({
    year: year ? Number(year) : undefined,
    includeArchived,
    type: type || undefined,
    search: search || undefined,
  });

  const createMut = useCreateHolidayMutation();
  const updateMut = useUpdateHolidayMutation();
  const archiveMut = useArchiveHolidayMutation();
  const restoreMut = useRestoreHolidayMutation();

  const openCreate = () => {
    setEditing(null);
    setName("");
    setHolidayDate("");
    setHolidayType("NATIONAL");
    setDescription("");
    setOptionalHoliday(false);
    setModalOpen(true);
  };

  const openEdit = (h: HolidayItem) => {
    setEditing(h);
    setName(h.name);
    setHolidayDate(h.holidayDate);
    setHolidayType(h.holidayType);
    setDescription(h.description ?? "");
    setOptionalHoliday(h.optionalHoliday);
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const payload = {
        name: name.trim(),
        holidayDate,
        holidayType,
        description: description.trim() || undefined,
        optionalHoliday,
        active: true,
      };
      if (editing) {
        await updateMut.mutateAsync({ id: editing.id, payload });
        toast.success("Holiday updated");
      } else {
        await createMut.mutateAsync(payload);
        toast.success("Holiday added (active for check-in & leave calculation)");
      }
      setModalOpen(false);
    } catch (err) {
      toast.error(extractApiError(err, "Unable to save holiday").message);
    }
  };

  const handleArchiveToggle = async (h: HolidayItem) => {
    try {
      if (h.archived) {
        await restoreMut.mutateAsync(h.id);
        toast.success("Holiday restored");
      } else {
        await archiveMut.mutateAsync(h.id);
        toast.success("Holiday archived");
      }
    } catch (err) {
      toast.error(extractApiError(err, "Action failed").message);
    }
  };

  const rows = query.data ?? [];

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap items-center gap-2">
          <Input
            className="h-9 w-52 text-xs"
            placeholder="Search holiday..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
          <Input
            type="number"
            className="h-9 w-24 text-xs"
            value={year}
            onChange={(e) => setYear(e.target.value)}
          />
          <select
            className="h-9 rounded-md border bg-background px-2 text-xs"
            value={type}
            onChange={(e) => setType(e.target.value as HolidayType | "")}
          >
            <option value="">All Types</option>
            <option value="NATIONAL">NATIONAL</option>
            <option value="REGIONAL">REGIONAL</option>
            <option value="COMPANY_OBSERVED">COMPANY_OBSERVED</option>
            <option value="OPTIONAL">OPTIONAL</option>
          </select>
          <label className="flex items-center gap-1.5 text-xs text-muted-foreground">
            <input
              type="checkbox"
              checked={includeArchived}
              onChange={(e) => setIncludeArchived(e.target.checked)}
            />
            Show Archived
          </label>
        </div>

        {canManage && (
          <Button size="sm" onClick={openCreate} className="gap-1">
            <Plus className="h-3.5 w-3.5" /> Add Holiday
          </Button>
        )}
      </div>

      {query.isLoading ? (
        <Loader />
      ) : rows.length === 0 ? (
        <EmptyState
          icon={Calendar}
          title="No holidays matched your filters"
          description="No configured holidays found for this calendar view."
        />
      ) : (
        <Card>
          <CardContent className="overflow-x-auto pt-4 text-xs">
            <table className="w-full text-left">
              <thead className="border-b text-muted-foreground">
                <tr>
                  <th className="py-2">Date</th>
                  <th className="py-2">Holiday Name</th>
                  <th className="py-2">Type</th>
                  <th className="py-2">Attendance / Leave Effect</th>
                  <th className="py-2">Status</th>
                  {canManage && <th className="py-2 text-right">Actions</th>}
                </tr>
              </thead>
              <tbody className="divide-y">
                {rows.map((h) => (
                  <tr key={h.id}>
                    <td className="py-2 font-mono">{h.holidayDate}</td>
                    <td className="py-2">
                      <div className="font-medium">{h.name}</div>
                      {h.description && (
                        <div className="text-[11px] text-muted-foreground">{h.description}</div>
                      )}
                    </td>
                    <td className="py-2">{h.holidayType}</td>
                    <td className="py-2">
                      {h.optionalHoliday ? "Optional (does not deduct auto leave)" : "Public Observed"}
                    </td>
                    <td className="py-2">
                      <Badge variant={h.archived ? "outline" : h.active ? "success" : "warning"}>
                        {h.archived ? "Archived" : h.active ? "Active" : "Inactive"}
                      </Badge>
                    </td>
                    {canManage && (
                      <td className="space-x-1 py-2 text-right">
                        <Button size="sm" variant="outline" onClick={() => openEdit(h)}>
                          Edit
                        </Button>
                        <Button size="sm" variant="ghost" onClick={() => handleArchiveToggle(h)}>
                          {h.archived ? <RotateCcw className="h-3.5 w-3.5" /> : <Archive className="h-3.5 w-3.5" />}
                        </Button>
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </CardContent>
        </Card>
      )}

      <Modal open={modalOpen} onOpenChange={setModalOpen}>
        <ModalContent>
          <ModalHeader>
            <ModalTitle>{editing ? "Edit Holiday" : "Add Holiday"}</ModalTitle>
            <ModalDescription>
              Configured active holidays enforce check-in blocks and leave day calculation.
            </ModalDescription>
          </ModalHeader>
          <form onSubmit={handleSave} className="space-y-3 text-xs">
            <div className="space-y-1">
              <Label>Holiday Name</Label>
              <Input value={name} onChange={(e) => setName(e.target.value)} required />
            </div>
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1">
                <Label>Date</Label>
                <Input type="date" value={holidayDate} onChange={(e) => setHolidayDate(e.target.value)} required />
              </div>
              <div className="space-y-1">
                <Label>Type</Label>
                <select
                  className="h-9 w-full rounded-md border bg-background px-2"
                  value={holidayType}
                  onChange={(e) => setHolidayType(e.target.value as HolidayType)}
                >
                  <option value="NATIONAL">NATIONAL</option>
                  <option value="REGIONAL">REGIONAL</option>
                  <option value="COMPANY_OBSERVED">COMPANY_OBSERVED</option>
                  <option value="OPTIONAL">OPTIONAL</option>
                </select>
              </div>
            </div>
            <div className="space-y-1">
              <Label>Description</Label>
              <Input value={description} onChange={(e) => setDescription(e.target.value)} />
            </div>
            <label className="flex items-center gap-2">
              <input
                type="checkbox"
                checked={optionalHoliday}
                onChange={(e) => setOptionalHoliday(e.target.checked)}
              />
              Mark as Optional Holiday
            </label>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>
                Cancel
              </Button>
              <Button type="submit" disabled={createMut.isPending || updateMut.isPending}>
                Save Holiday
              </Button>
            </div>
          </form>
        </ModalContent>
      </Modal>
    </div>
  );
}

export function UserAdministrationTab({ canManageRoles }: { canManageRoles: boolean }) {
  const [search, setSearch] = useState("");
  const [pendingConfirm, setPendingConfirm] = useState<{
    title: string;
    description: string;
    action: () => Promise<void>;
  } | null>(null);

  const usersQuery = useAdminUsersQuery(true);
  const statusMut = useUpdateUserStatusMutation();
  const roleMut = useUpdateUserRoleMutation();
  const resetMut = useInitiatePasswordResetMutation();

  const users = (usersQuery.data ?? []).filter((u) => {
    if (!search.trim()) return true;
    const q = search.trim().toLowerCase();
    return (
      u.email.toLowerCase().includes(q) ||
      `${u.firstName} ${u.lastName}`.toLowerCase().includes(q) ||
      u.employeeId.toLowerCase().includes(q)
    );
  });

  const confirmStatusChange = (u: AdminUserItem, nextStatus: AccountStatus) => {
    setPendingConfirm({
      title: `Change status for ${u.email}?`,
      description: `Update account status from ${u.status} to ${nextStatus}. Non-active statuses immediately invalidate active JWT & refresh sessions.`,
      action: async () => {
        try {
          await statusMut.mutateAsync({ id: u.id, status: nextStatus, reason: "Settings Admin update" });
          toast.success(`Updated ${u.email} status to ${nextStatus}`);
        } catch (err) {
          toast.error(extractApiError(err, "Unable to update status").message);
        }
      },
    });
  };

  const confirmRoleChange = (u: AdminUserItem, nextRole: UserRole) => {
    setPendingConfirm({
      title: `Change role for ${u.email}?`,
      description: `Reassign privileges from ${u.role} to ${nextRole}. Existing active tokens will be invalidated immediately.`,
      action: async () => {
        try {
          await roleMut.mutateAsync({ id: u.id, role: nextRole, reason: "Role governance update" });
          toast.success(`Updated ${u.email} role to ${nextRole}`);
        } catch (err) {
          toast.error(extractApiError(err, "Unable to update role").message);
        }
      },
    });
  };

  const confirmReset = (u: AdminUserItem) => {
    setPendingConfirm({
      title: `Initiate password reset for ${u.email}?`,
      description: "Issues a time-limited reset token and invalidates all active sessions for this user.",
      action: async () => {
        try {
          const res = await resetMut.mutateAsync(u.id);
          toast.success(res.message);
        } catch (err) {
          toast.error(extractApiError(err, "Unable to initiate password reset").message);
        }
      },
    });
  };

  if (usersQuery.isLoading) return <Loader />;

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <Input
          className="h-9 w-64 text-xs"
          placeholder="Search user by name, email, code..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <Badge variant="outline" className="gap-1 text-xs">
          <Users className="h-3.5 w-3.5" /> {users.length} accounts
        </Badge>
      </div>

      <Card>
        <CardContent className="overflow-x-auto pt-4 text-xs">
          <table className="w-full text-left">
            <thead className="border-b text-muted-foreground">
              <tr>
                <th className="py-2">User & Employee Code</th>
                <th className="py-2">Department / Designation</th>
                <th className="py-2">Role</th>
                <th className="py-2">Account Status</th>
                <th className="py-2 text-right">Security Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y">
              {users.map((u) => (
                <tr key={u.id}>
                  <td className="py-2">
                    <div className="font-medium">{u.firstName} {u.lastName} ({u.employeeId})</div>
                    <div className="text-[11px] text-muted-foreground">{u.email}</div>
                  </td>
                  <td className="py-2">
                    <div>{u.department}</div>
                    <div className="text-[11px] text-muted-foreground">{u.designation}</div>
                  </td>
                  <td className="py-2">
                    {canManageRoles ? (
                      <select
                        className="h-8 rounded border bg-background px-2 text-xs"
                        value={u.role}
                        onChange={(e) => confirmRoleChange(u, e.target.value as UserRole)}
                      >
                        <option value="SUPER_ADMIN">SUPER_ADMIN</option>
                        <option value="HR_ADMIN">HR_ADMIN</option>
                        <option value="SENIOR_MANAGER">SENIOR_MANAGER</option>
                        <option value="EMPLOYEE">EMPLOYEE</option>
                      </select>
                    ) : (
                      <Badge variant="outline">{u.role}</Badge>
                    )}
                  </td>
                  <td className="py-2">
                    <select
                      className="h-8 rounded border bg-background px-2 text-xs"
                      value={u.status}
                      onChange={(e) => confirmStatusChange(u, e.target.value as AccountStatus)}
                    >
                      <option value="ACTIVE">ACTIVE</option>
                      <option value="INACTIVE">INACTIVE</option>
                      <option value="SUSPENDED">SUSPENDED</option>
                    </select>
                  </td>
                  <td className="py-2 text-right">
                    <Button
                      size="sm"
                      variant="outline"
                      onClick={() => confirmReset(u)}
                      className="gap-1"
                    >
                      <KeyRound className="h-3.5 w-3.5" /> Reset Password
                    </Button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </CardContent>
      </Card>

      <ConfirmationDialog
        open={Boolean(pendingConfirm)}
        onOpenChange={(open) => !open && setPendingConfirm(null)}
        title={pendingConfirm?.title ?? "Confirm action"}
        description={pendingConfirm?.description ?? ""}
        confirmLabel="Proceed"
        onConfirm={() => {
          void pendingConfirm?.action();
        }}
      />
    </div>
  );
}

export function PersonalPreferencesTab({ workspace }: { workspace: SettingsWorkspace }) {
  const { setTheme } = useTheme();
  const p = workspace.personalPreferences;

  const [themePref, setThemePref] = useState<ThemePreference>(p.themePreference);
  const [emailEnabled, setEmailEnabled] = useState(p.emailNotificationsEnabled);
  const [leaveNotif, setLeaveNotif] = useState(p.notifyLeaveEvents);
  const [attNotif, setAttNotif] = useState(p.notifyAttendanceEvents);
  const [payNotif, setPayNotif] = useState(p.notifyPayrollEvents);
  const [recNotif, setRecNotif] = useState(p.notifyRecruitmentEvents);
  const [docNotif, setDocNotif] = useState(p.notifyDocumentEvents);
  const [hdNotif, setHdNotif] = useState(p.notifyHelpdeskEvents);

  const mut = useUpdatePersonalPreferencesMutation();

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await mut.mutateAsync({
        themePreference: themePref,
        emailNotificationsEnabled: emailEnabled,
        notifyLeaveEvents: leaveNotif,
        notifyAttendanceEvents: attNotif,
        notifyPayrollEvents: payNotif,
        notifyRecruitmentEvents: recNotif,
        notifyDocumentEvents: docNotif,
        notifyHelpdeskEvents: hdNotif,
      });
      setTheme(themePref.toLowerCase());
      toast.success("Personal theme and notification preferences saved");
    } catch (err) {
      toast.error(extractApiError(err, "Unable to update personal preferences").message);
    }
  };

  return (
    <Card className="max-w-2xl">
      <CardHeader>
        <CardTitle className="flex items-center gap-2 text-base">
          <Bell className="h-4 w-4 text-primary" /> Personal Theme & Notification Preferences
        </CardTitle>
        <CardDescription className="text-xs">
          Customize UI appearance and choose which module alerts appear in your notification drawer.
        </CardDescription>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleSave} className="space-y-4 text-xs">
          <div className="space-y-1">
            <Label>Interface Theme</Label>
            <select
              className="h-9 w-full rounded-md border bg-background px-2"
              value={themePref}
              onChange={(e) => setThemePref(e.target.value as ThemePreference)}
            >
              <option value="SYSTEM">Follow System Theme</option>
              <option value="LIGHT">Light Mode</option>
              <option value="DARK">Dark Mode</option>
            </select>
          </div>

          <div className="space-y-2 border-t pt-3">
            <p className="font-semibold">Module Notification Toggles</p>
            <label className="flex items-center gap-2">
              <input type="checkbox" checked={emailEnabled} onChange={(e) => setEmailEnabled(e.target.checked)} />
              Enable email notifications where configured
            </label>
            <label className="flex items-center gap-2">
              <input type="checkbox" checked={leaveNotif} onChange={(e) => setLeaveNotif(e.target.checked)} />
              Leave request & approval updates
            </label>
            <label className="flex items-center gap-2">
              <input type="checkbox" checked={attNotif} onChange={(e) => setAttNotif(e.target.checked)} />
              Attendance correction alerts
            </label>
            <label className="flex items-center gap-2">
              <input type="checkbox" checked={payNotif} onChange={(e) => setPayNotif(e.target.checked)} />
              Payroll run & published payslip alerts
            </label>
            <label className="flex items-center gap-2">
              <input type="checkbox" checked={recNotif} onChange={(e) => setRecNotif(e.target.checked)} />
              Recruitment interview & offer workflow notifications
            </label>
            <label className="flex items-center gap-2">
              <input type="checkbox" checked={docNotif} onChange={(e) => setDocNotif(e.target.checked)} />
              Document verification, expiry & request notifications
            </label>
            <label className="flex items-center gap-2">
              <input type="checkbox" checked={hdNotif} onChange={(e) => setHdNotif(e.target.checked)} />
              Helpdesk ticket & SLA escalation notifications
            </label>
          </div>

          <Button type="submit" disabled={mut.isPending}>
            {mut.isPending ? "Saving..." : "Save Personal Preferences"}
          </Button>
        </form>
      </CardContent>
    </Card>
  );
}

export function PolicyHubAndAuditTabs({
  workspace,
  mode,
}: {
  workspace: SettingsWorkspace;
  mode: "policies" | "audit";
}) {
  const navigate = useNavigate();
  const [section, setSection] = useState("");
  const [page, setPage] = useState(0);
  const auditQuery = useSettingsAuditQuery({ section: section || undefined, page, size: 15 }, mode === "audit");

  if (mode === "policies") {
    return (
      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        {workspace.modulePolicies.map((pol) => (
          <Card key={pol.moduleKey} className="flex flex-col justify-between">
            <CardHeader className="pb-2">
              <CardTitle className="flex items-center gap-2 text-sm">
                <Shield className="h-4 w-4 text-primary" /> {pol.title}
              </CardTitle>
              <CardDescription className="text-xs">{pol.summary}</CardDescription>
            </CardHeader>
            <CardContent className="pt-0">
              <Button
                size="sm"
                variant="outline"
                onClick={() => navigate(pol.routePath)}
                className="gap-1.5"
              >
                Open {pol.moduleKey} Configuration <ExternalLink className="h-3 w-3" />
              </Button>
            </CardContent>
          </Card>
        ))}
      </div>
    );
  }

  return (
    <div className="space-y-4">
      <div className="flex items-center gap-2">
        <select
          className="h-9 rounded-md border bg-background px-2 text-xs"
          value={section}
          onChange={(e) => {
            setSection(e.target.value);
            setPage(0);
          }}
        >
          <option value="">All Audit Sections</option>
          <option value="COMPANY_PROFILE">COMPANY_PROFILE</option>
          <option value="GENERAL_PREFERENCES">GENERAL_PREFERENCES</option>
          <option value="HOLIDAY_CALENDAR">HOLIDAY_CALENDAR</option>
          <option value="USER_ADMINISTRATION">USER_ADMINISTRATION</option>
        </select>
      </div>

      {auditQuery.isLoading ? (
        <Loader />
      ) : (auditQuery.data?.items ?? []).length === 0 ? (
        <EmptyState
          icon={History}
          title="No configuration audit records yet"
          description="Changes to company settings, holidays, and user access appear here automatically."
        />
      ) : (
        <>
          <Card>
            <CardContent className="overflow-x-auto pt-4 text-xs">
              <table className="w-full text-left">
                <thead className="border-b text-muted-foreground">
                  <tr>
                    <th className="py-2">Timestamp</th>
                    <th className="py-2">Section & Action</th>
                    <th className="py-2">Target</th>
                    <th className="py-2">Previous → New</th>
                    <th className="py-2">Performed By</th>
                  </tr>
                </thead>
                <tbody className="divide-y">
                  {(auditQuery.data?.items ?? []).map((log) => (
                    <tr key={log.id}>
                      <td className="py-2 font-mono">{new Date(log.performedAt).toLocaleString()}</td>
                      <td className="py-2">
                        <div className="font-semibold">{log.action}</div>
                        <div className="text-[11px] text-muted-foreground">{log.section}</div>
                      </td>
                      <td className="py-2">
                        {log.targetEntity}: {log.targetIdentifier ?? "—"}
                      </td>
                      <td className="py-2">
                        <span className="text-muted-foreground">{log.previousSummary ?? "—"}</span> →{" "}
                        <span className="font-medium">{log.newSummary ?? "—"}</span>
                      </td>
                      <td className="py-2">{log.performedByName ?? "System"}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </CardContent>
          </Card>

          <Pagination
            page={page + 1}
            totalPages={Math.max(1, auditQuery.data?.totalPages ?? 1)}
            onPrevious={() => setPage((p) => Math.max(0, p - 1))}
            onNext={() => setPage((p) => p + 1)}
          />
        </>
      )}
    </div>
  );
}
