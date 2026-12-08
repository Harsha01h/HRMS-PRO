import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import {
  Briefcase,
  CheckCircle2,
  Download,
  FileUp,
  History,
  Lock,
  PauseCircle,
  Plus,
  Send,
  UserPlus,
  Users,
  XCircle,
} from "lucide-react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { DataGrid, type DataGridColumn } from "@/components/ui/data-grid";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { EmptyState } from "@/components/ui/empty-state";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Pagination } from "@/components/ui/pagination";
import { SearchInput } from "@/components/ui/search-input";
import { departmentsApi } from "@/features/departments/api/departments-api";
import { extractApiError } from "@/features/departments/lib/api-error";
import { employeesApi } from "@/features/employees/api/employees-api";
import { triggerBlobDownload } from "@/features/payroll/lib/payroll-format";
import { recruitmentApi } from "@/features/recruitment/api/recruitment-api";
import {
  useCandidatesQuery,
  useCreateApplicationMutation,
  useJobsQuery,
  useSaveCandidateMutation,
  useSaveJobMutation,
  useUpdateJobStatusMutation,
  useUploadResumeMutation,
} from "@/features/recruitment/hooks/use-recruitment";
import {
  formatStageLabel,
  getJobStatusVariant,
  getStageVariant,
} from "@/features/recruitment/lib/recruitment-format";
import type { EmploymentType } from "@/types/employee";
import type {
  CandidateItem,
  CandidateSource,
  JobApplicationItem,
  JobOpeningItem,
  JobStatus,
  WorkMode,
} from "@/types/recruitment";

export function JobOpeningsTab({ isHrOrSuperAdmin }: { isHrOrSuperAdmin: boolean }) {
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState<JobStatus | "">("");
  const [departmentId, setDepartmentId] = useState("");
  const [page, setPage] = useState(0);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<JobOpeningItem | null>(null);
  const [jobCode, setJobCode] = useState("");
  const [jobTitle, setJobTitle] = useState("");
  const [formDeptId, setFormDeptId] = useState("");
  const [designation, setDesignation] = useState("");
  const [employmentType, setEmploymentType] = useState<EmploymentType>("FULL_TIME");
  const [workLocation, setWorkLocation] = useState("Bengaluru / Hybrid");
  const [workMode, setWorkMode] = useState<WorkMode>("HYBRID");
  const [vacancies, setVacancies] = useState("1");
  const [minExp, setMinExp] = useState("2");
  const [maxExp, setMaxExp] = useState("6");
  const [skills, setSkills] = useState("Java, Spring Boot, PostgreSQL");
  const [jobDescription, setJobDescription] = useState("");
  const [minSalary, setMinSalary] = useState("1200000");
  const [maxSalary, setMaxSalary] = useState("2000000");
  const [hiringManagerId, setHiringManagerId] = useState("");
  const [deadline, setDeadline] = useState(() => {
    const d = new Date();
    d.setDate(d.getDate() + 30);
    return d.toISOString().slice(0, 10);
  });

  const jobsQuery = useJobsQuery(
    {
      search,
      departmentId: departmentId || undefined,
      status: statusFilter || undefined,
      page,
      size: 10,
    },
    true,
  );
  const deptsQuery = useQuery({
    queryKey: ["recruitment", "departments"],
    queryFn: () => departmentsApi.list({ page: 0, size: 100, sortBy: "departmentName", sortDir: "asc" }),
  });
  const empsQuery = useQuery({
    queryKey: ["recruitment", "employees"],
    queryFn: () => employeesApi.list({ page: 0, size: 100, sortBy: "employeeCode", sortDir: "asc" }),
    enabled: isHrOrSuperAdmin,
  });

  const saveMutation = useSaveJobMutation();
  const statusMutation = useUpdateJobStatusMutation();

  function openCreate() {
    setEditing(null);
    setJobCode(`REQ-${new Date().getFullYear()}-${String((jobsQuery.data?.totalElements ?? 0) + 101)}`);
    setJobTitle("");
    setFormDeptId(deptsQuery.data?.items?.[0]?.id ?? "");
    setDesignation("");
    setEmploymentType("FULL_TIME");
    setWorkLocation("Bengaluru");
    setWorkMode("HYBRID");
    setVacancies("1");
    setMinExp("2");
    setMaxExp("5");
    setSkills("Java, Spring Boot, React");
    setJobDescription("Core engineering / functional domain role.");
    setMinSalary("1200000");
    setMaxSalary("1800000");
    setHiringManagerId("");
    setModalOpen(true);
  }

  function openEdit(j: JobOpeningItem) {
    setEditing(j);
    setJobCode(j.jobCode);
    setJobTitle(j.jobTitle);
    setFormDeptId(j.departmentId);
    setDesignation(j.designation);
    setEmploymentType(j.employmentType);
    setWorkLocation(j.workLocation);
    setWorkMode(j.workMode);
    setVacancies(String(j.numberOfVacancies));
    setMinExp(String(j.minimumExperience));
    setMaxExp(String(j.maximumExperience));
    setSkills(j.requiredSkills);
    setJobDescription(j.jobDescription);
    setMinSalary(j.salaryRangeMinimum ? String(j.salaryRangeMinimum) : "");
    setMaxSalary(j.salaryRangeMaximum ? String(j.salaryRangeMaximum) : "");
    setHiringManagerId(j.hiringManagerId ?? "");
    if (j.applicationDeadline) setDeadline(j.applicationDeadline);
    setModalOpen(true);
  }

  async function handleSave(e: React.FormEvent) {
    e.preventDefault();
    try {
      await saveMutation.mutateAsync({
        id: editing?.id,
        payload: {
          jobCode,
          jobTitle,
          departmentId: formDeptId,
          designation,
          employmentType,
          workLocation,
          workMode,
          numberOfVacancies: Number(vacancies) || 1,
          minimumExperience: Number(minExp) || 0,
          maximumExperience: Number(maxExp) || 0,
          requiredSkills: skills,
          jobDescription,
          salaryRangeMinimum: minSalary ? Number(minSalary) : null,
          salaryRangeMaximum: maxSalary ? Number(maxSalary) : null,
          hiringManagerId: hiringManagerId || null,
          applicationDeadline: deadline || null,
        },
      });
      toast.success(editing ? "Job opening updated." : "Draft job opening created.");
      setModalOpen(false);
    } catch (err) {
      toast.error(extractApiError(err, "Unable to save job opening.").message);
    }
  }

  async function handleStatus(id: string, status: JobStatus, label: string) {
    try {
      await statusMutation.mutateAsync({ id, status });
      toast.success(`Job opening marked ${label}.`);
    } catch (err) {
      toast.error(extractApiError(err, `Failed to mark job ${label}.`).message);
    }
  }

  const columns: DataGridColumn<JobOpeningItem>[] = [
    {
      key: "title",
      header: "Requisition",
      render: (r) => (
        <div>
          <div className="font-semibold text-foreground">{r.jobTitle}</div>
          <div className="text-xs text-muted-foreground">
            {r.jobCode} • {r.departmentName} • {r.workMode} ({r.workLocation})
          </div>
        </div>
      ),
    },
    {
      key: "vacancies",
      header: "Vacancies",
      render: (r) => (
        <div className="text-sm">
          <span className="font-semibold text-foreground">
            {r.filledVacancies} / {r.numberOfVacancies}
          </span>{" "}
          <span className="text-xs text-muted-foreground">filled</span>
          <div className="text-xs text-muted-foreground">{r.applicationCount} applicant(s)</div>
        </div>
      ),
    },
    {
      key: "exp",
      header: "Experience & HM",
      render: (r) => (
        <div className="text-xs text-muted-foreground">
          <div className="font-medium text-foreground">
            {r.minimumExperience}–{r.maximumExperience} yrs
          </div>
          <div>HM: {r.hiringManagerName ?? "Unassigned"}</div>
        </div>
      ),
    },
    {
      key: "status",
      header: "Status",
      render: (r) => <Badge variant={getJobStatusVariant(r.status)}>{r.status}</Badge>,
    },
    {
      key: "actions",
      header: "Actions",
      render: (r) =>
        isHrOrSuperAdmin ? (
          <div className="flex flex-wrap gap-1.5">
            {r.status !== "CLOSED" && r.status !== "CANCELLED" ? (
              <Button size="sm" variant="outline" onClick={() => openEdit(r)}>
                Edit
              </Button>
            ) : null}
            {(r.status === "DRAFT" || r.status === "ON_HOLD") ? (
              <Button size="sm" variant="primary" onClick={() => handleStatus(r.id, "OPEN", "OPEN")}>
                <CheckCircle2 className="mr-1 h-3.5 w-3.5" />
                Publish
              </Button>
            ) : null}
            {r.status === "OPEN" ? (
              <>
                <Button size="sm" variant="outline" onClick={() => handleStatus(r.id, "ON_HOLD", "ON HOLD")}>
                  <PauseCircle className="mr-1 h-3.5 w-3.5" />
                  Hold
                </Button>
                <Button size="sm" variant="secondary" onClick={() => handleStatus(r.id, "CLOSED", "CLOSED")}>
                  <Lock className="mr-1 h-3.5 w-3.5" />
                  Close
                </Button>
              </>
            ) : null}
            {(r.status === "DRAFT" || r.status === "OPEN" || r.status === "ON_HOLD") ? (
              <Button size="sm" variant="danger" onClick={() => handleStatus(r.id, "CANCELLED", "CANCELLED")}>
                <XCircle className="mr-1 h-3.5 w-3.5" />
                Cancel
              </Button>
            ) : null}
          </div>
        ) : (
          <span className="text-xs text-muted-foreground">Scoped Read Access</span>
        ),
    },
  ];

  const data = jobsQuery.data;

  return (
    <Card>
      <CardHeader>
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <CardTitle>Job Openings & Requisitions</CardTitle>
            <CardDescription>
              Create requisitions, publish openings internally, and track vacancy utilization.
            </CardDescription>
          </div>
          {isHrOrSuperAdmin ? (
            <Button onClick={openCreate}>
              <Plus className="mr-1.5 h-4 w-4" />
              New Job Opening
            </Button>
          ) : null}
        </div>
      </CardHeader>
      <CardContent className="space-y-4">
        <div className="flex flex-wrap items-center gap-3">
          <SearchInput
            className="w-full sm:w-64"
            placeholder="Search job title, code, skills..."
            value={search}
            onChange={(e) => {
              setSearch(e.target.value);
              setPage(0);
            }}
          />
          <select
            className="h-10 rounded-lg border border-input bg-background px-3 text-sm"
            value={departmentId}
            onChange={(e) => {
              setDepartmentId(e.target.value);
              setPage(0);
            }}
          >
            <option value="">All Departments</option>
            {(deptsQuery.data?.items ?? []).map((d) => (
              <option key={d.id} value={d.id}>
                {d.departmentName}
              </option>
            ))}
          </select>
          <select
            className="h-10 rounded-lg border border-input bg-background px-3 text-sm"
            value={statusFilter}
            onChange={(e) => {
              setStatusFilter(e.target.value as JobStatus | "");
              setPage(0);
            }}
          >
            <option value="">All Statuses</option>
            <option value="OPEN">OPEN</option>
            <option value="DRAFT">DRAFT</option>
            <option value="ON_HOLD">ON HOLD</option>
            <option value="CLOSED">CLOSED</option>
            <option value="CANCELLED">CANCELLED</option>
          </select>
        </div>

        <DataGrid
          columns={columns}
          emptyState={
            <EmptyState
              description="No job openings match the active filters."
              icon={Briefcase}
              title="No job openings"
            />
          }
          getRowKey={(r) => r.id}
          rows={data?.items ?? []}
        />

        {data && data.totalPages > 1 ? (
          <Pagination
            onNext={() => setPage((p) => p + 1)}
            onPrevious={() => setPage((p) => Math.max(0, p - 1))}
            page={data.page + 1}
            totalPages={data.totalPages}
          />
        ) : null}
      </CardContent>

      <Dialog open={modalOpen} onOpenChange={setModalOpen}>
        <DialogContent className="max-h-[90vh] max-w-2xl overflow-y-auto">
          <DialogHeader>
            <DialogTitle>{editing ? "Edit Job Opening" : "Create Job Opening"}</DialogTitle>
            <DialogDescription>
              Internal ATS requisition (does not automatically post to external job boards).
            </DialogDescription>
          </DialogHeader>
          <form className="space-y-4" onSubmit={handleSave}>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label>Job Code</Label>
                <Input required value={jobCode} onChange={(e) => setJobCode(e.target.value.toUpperCase())} />
              </div>
              <div>
                <Label>Job Title</Label>
                <Input required value={jobTitle} onChange={(e) => setJobTitle(e.target.value)} />
              </div>
            </div>
            <div className="grid grid-cols-3 gap-3">
              <div>
                <Label>Department</Label>
                <select
                  className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                  required
                  value={formDeptId}
                  onChange={(e) => setFormDeptId(e.target.value)}
                >
                  <option value="">Select department</option>
                  {(deptsQuery.data?.items ?? []).map((d) => (
                    <option key={d.id} value={d.id}>
                      {d.departmentName}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <Label>Designation</Label>
                <Input required value={designation} onChange={(e) => setDesignation(e.target.value)} />
              </div>
              <div>
                <Label>Vacancies</Label>
                <Input min="1" required type="number" value={vacancies} onChange={(e) => setVacancies(e.target.value)} />
              </div>
            </div>
            <div className="grid grid-cols-3 gap-3">
              <div>
                <Label>Work Mode</Label>
                <select
                  className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                  value={workMode}
                  onChange={(e) => setWorkMode(e.target.value as WorkMode)}
                >
                  <option value="HYBRID">Hybrid</option>
                  <option value="ONSITE">Onsite</option>
                  <option value="REMOTE">Remote</option>
                </select>
              </div>
              <div>
                <Label>Location</Label>
                <Input required value={workLocation} onChange={(e) => setWorkLocation(e.target.value)} />
              </div>
              <div>
                <Label>Application Deadline</Label>
                <Input type="date" value={deadline} onChange={(e) => setDeadline(e.target.value)} />
              </div>
            </div>
            <div className="grid grid-cols-4 gap-3">
              <div>
                <Label>Min Exp (yrs)</Label>
                <Input min="0" required step="0.5" type="number" value={minExp} onChange={(e) => setMinExp(e.target.value)} />
              </div>
              <div>
                <Label>Max Exp (yrs)</Label>
                <Input min="0" required step="0.5" type="number" value={maxExp} onChange={(e) => setMaxExp(e.target.value)} />
              </div>
              <div>
                <Label>Min Salary</Label>
                <Input min="0" type="number" value={minSalary} onChange={(e) => setMinSalary(e.target.value)} />
              </div>
              <div>
                <Label>Max Salary</Label>
                <Input min="0" type="number" value={maxSalary} onChange={(e) => setMaxSalary(e.target.value)} />
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label>Hiring Manager</Label>
                <select
                  className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                  value={hiringManagerId}
                  onChange={(e) => setHiringManagerId(e.target.value)}
                >
                  <option value="">Unassigned</option>
                  {(empsQuery.data?.items ?? []).map((emp) => (
                    <option key={emp.id} value={emp.id}>
                      {emp.employeeCode} — {emp.firstName} {emp.lastName}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <Label>Required Skills</Label>
                <Input required value={skills} onChange={(e) => setSkills(e.target.value)} />
              </div>
            </div>
            <div>
              <Label>Job Description</Label>
              <textarea
                className="mt-1 w-full rounded-lg border border-input bg-background p-2.5 text-sm"
                required
                rows={3}
                value={jobDescription}
                onChange={(e) => setJobDescription(e.target.value)}
              />
            </div>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>
                Cancel
              </Button>
              <Button disabled={saveMutation.isPending} type="submit">
                {saveMutation.isPending ? "Saving..." : "Save Requisition"}
              </Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>
    </Card>
  );
}

export function CandidatesTab() {
  const [search, setSearch] = useState("");
  const [skill, setSkill] = useState("");
  const [source, setSource] = useState<CandidateSource | "">("");
  const [page, setPage] = useState(0);

  const [createOpen, setCreateOpen] = useState(false);
  const [firstName, setFirstName] = useState("");
  const [lastName, setLastName] = useState("");
  const [email, setEmail] = useState("");
  const [phone, setPhone] = useState("+91 98000 11223");
  const [currentLocation, setCurrentLocation] = useState("Bengaluru");
  const [currentCompany, setCurrentCompany] = useState("");
  const [currentDesignation, setCurrentDesignation] = useState("");
  const [totalExperience, setTotalExperience] = useState("4");
  const [relevantExperience, setRelevantExperience] = useState("3.5");
  const [skills, setSkills] = useState("Java, Spring Boot, React");
  const [expectedSalary, setExpectedSalary] = useState("1500000");
  const [candSource, setCandSource] = useState<CandidateSource>("LINKEDIN");

  const [applyCandidate, setApplyCandidate] = useState<CandidateItem | null>(null);
  const [applyJobId, setApplyJobId] = useState("");
  const [screeningNotes, setScreeningNotes] = useState("");
  const [historyCandidate, setHistoryCandidate] = useState<CandidateItem | null>(null);
  const [historyApps, setHistoryApps] = useState<JobApplicationItem[]>([]);

  const candidatesQuery = useCandidatesQuery(
    { search, skill, source: source || undefined, page, size: 10 },
    true,
  );
  const openJobsQuery = useJobsQuery({ status: "OPEN", page: 0, size: 50 }, true);
  const saveCandidateMutation = useSaveCandidateMutation();
  const uploadResumeMutation = useUploadResumeMutation();
  const createAppMutation = useCreateApplicationMutation();

  async function handleSaveCandidate(e: React.FormEvent) {
    e.preventDefault();
    try {
      await saveCandidateMutation.mutateAsync({
        payload: {
          firstName,
          lastName,
          email,
          phone,
          currentLocation,
          currentCompany,
          currentDesignation,
          totalExperience: Number(totalExperience) || 0,
          relevantExperience: Number(relevantExperience) || 0,
          skills,
          expectedSalary: expectedSalary ? Number(expectedSalary) : null,
          source: candSource,
        },
      });
      toast.success("Candidate profile saved.");
      setCreateOpen(false);
      setFirstName("");
      setLastName("");
      setEmail("");
    } catch (err) {
      toast.error(extractApiError(err, "Unable to save candidate.").message);
    }
  }

  async function handleResumePick(candidateId: string, file: File | undefined) {
    if (!file) return;
    try {
      await uploadResumeMutation.mutateAsync({ candidateId, file });
      toast.success(`Uploaded resume ${file.name}.`);
    } catch (err) {
      toast.error(extractApiError(err, "Failed to upload resume.").message);
    }
  }

  async function handleApplySubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!applyCandidate || !applyJobId) return;
    try {
      await createAppMutation.mutateAsync({
        candidateId: applyCandidate.id,
        jobOpeningId: applyJobId,
        screeningNotes,
      });
      toast.success(`Application created for ${applyCandidate.fullName}.`);
      setApplyCandidate(null);
      setScreeningNotes("");
    } catch (err) {
      toast.error(extractApiError(err, "Failed to create job application.").message);
    }
  }

  async function openHistory(cand: CandidateItem) {
    setHistoryCandidate(cand);
    try {
      const apps = await recruitmentApi.listCandidateApplications(cand.id);
      setHistoryApps(apps);
    } catch {
      setHistoryApps([]);
    }
  }

  const columns: DataGridColumn<CandidateItem>[] = [
    {
      key: "name",
      header: "Candidate",
      render: (r) => (
        <div>
          <div className="font-semibold text-foreground">
            {r.fullName} ({r.candidateCode})
          </div>
          <div className="text-xs text-muted-foreground">
            {r.email} • {r.phone}
          </div>
        </div>
      ),
    },
    {
      key: "skills",
      header: "Profile & Skills",
      render: (r) => (
        <div className="text-xs">
          <div className="font-medium text-foreground">
            {r.totalExperience}y total ({r.relevantExperience}y rel) • {r.source}
          </div>
          <div className="max-w-[260px] truncate text-muted-foreground">{r.skills}</div>
        </div>
      ),
    },
    {
      key: "resume",
      header: "Resume",
      render: (r) => (
        <div className="flex flex-wrap items-center gap-2">
          <label className="inline-flex cursor-pointer items-center gap-1 rounded-lg border border-border px-2.5 py-1 text-xs font-medium hover:bg-accent">
            <FileUp className="h-3.5 w-3.5" />
            {r.hasResume ? "Replace" : "Upload PDF/DOCX"}
            <input
              accept=".pdf,.docx,application/pdf,application/vnd.openxmlformats-officedocument.wordprocessingml.document"
              className="hidden"
              type="file"
              onChange={(e) => {
                handleResumePick(r.id, e.target.files?.[0]);
                e.currentTarget.value = "";
              }}
            />
          </label>
          {r.hasResume ? (
            <Button
              size="sm"
              variant="outline"
              onClick={async () => {
                try {
                  const blob = await recruitmentApi.downloadResume(r.id);
                  triggerBlobDownload(blob, r.resumeOriginalFilename ?? `${r.candidateCode}.pdf`);
                } catch (err) {
                  toast.error(extractApiError(err, "Resume download failed.").message);
                }
              }}
            >
              <Download className="mr-1 h-3.5 w-3.5" />
              CV
            </Button>
          ) : null}
        </div>
      ),
    },
    {
      key: "actions",
      header: "Actions",
      render: (r) => (
        <div className="flex flex-wrap gap-1.5">
          <Button
            size="sm"
            variant="primary"
            onClick={() => {
              setApplyCandidate(r);
              setApplyJobId(openJobsQuery.data?.items?.[0]?.id ?? "");
            }}
          >
            <Send className="mr-1 h-3.5 w-3.5" />
            Apply
          </Button>
          <Button size="sm" variant="outline" onClick={() => openHistory(r)}>
            <History className="mr-1 h-3.5 w-3.5" />
            Apps
          </Button>
        </div>
      ),
    },
  ];

  const data = candidatesQuery.data;

  return (
    <Card>
      <CardHeader>
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <CardTitle>Candidate Directory & Resumes</CardTitle>
            <CardDescription>
              Register candidates, securely upload PDF/DOCX resumes, and associate talent with open requisitions.
            </CardDescription>
          </div>
          <Button onClick={() => setCreateOpen(true)}>
            <UserPlus className="mr-1.5 h-4 w-4" />
            Register Candidate
          </Button>
        </div>
      </CardHeader>
      <CardContent className="space-y-4">
        <div className="flex flex-wrap gap-3">
          <SearchInput
            className="w-full sm:w-64"
            placeholder="Search name, email, code..."
            value={search}
            onChange={(e) => {
              setSearch(e.target.value);
              setPage(0);
            }}
          />
          <Input
            className="w-48"
            placeholder="Filter by skill..."
            value={skill}
            onChange={(e) => {
              setSkill(e.target.value);
              setPage(0);
            }}
          />
          <select
            className="h-10 rounded-lg border border-input bg-background px-3 text-sm"
            value={source}
            onChange={(e) => {
              setSource(e.target.value as CandidateSource | "");
              setPage(0);
            }}
          >
            <option value="">All Sources</option>
            <option value="LINKEDIN">LinkedIn</option>
            <option value="REFERRAL">Referral</option>
            <option value="DIRECT_APPLICATION">Direct</option>
            <option value="JOB_PORTAL">Job Portal</option>
            <option value="CONSULTANCY">Consultancy</option>
            <option value="CAMPUS">Campus</option>
          </select>
        </div>

        <DataGrid
          columns={columns}
          emptyState={
            <EmptyState
              description="No candidate profiles match your current filter."
              icon={Users}
              title="No candidates found"
            />
          }
          getRowKey={(r) => r.id}
          rows={data?.items ?? []}
        />

        {data && data.totalPages > 1 ? (
          <Pagination
            onNext={() => setPage((p) => p + 1)}
            onPrevious={() => setPage((p) => Math.max(0, p - 1))}
            page={data.page + 1}
            totalPages={data.totalPages}
          />
        ) : null}
      </CardContent>

      <Dialog open={createOpen} onOpenChange={setCreateOpen}>
        <DialogContent className="max-h-[90vh] max-w-2xl overflow-y-auto">
          <DialogHeader>
            <DialogTitle>Register Candidate Profile</DialogTitle>
            <DialogDescription>Duplicate email/phone detection is enforced automatically.</DialogDescription>
          </DialogHeader>
          <form className="space-y-4" onSubmit={handleSaveCandidate}>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label>First Name</Label>
                <Input required value={firstName} onChange={(e) => setFirstName(e.target.value)} />
              </div>
              <div>
                <Label>Last Name</Label>
                <Input required value={lastName} onChange={(e) => setLastName(e.target.value)} />
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label>Email</Label>
                <Input required type="email" value={email} onChange={(e) => setEmail(e.target.value)} />
              </div>
              <div>
                <Label>Phone</Label>
                <Input required value={phone} onChange={(e) => setPhone(e.target.value)} />
              </div>
            </div>
            <div className="grid grid-cols-3 gap-3">
              <div>
                <Label>Current Company</Label>
                <Input value={currentCompany} onChange={(e) => setCurrentCompany(e.target.value)} />
              </div>
              <div>
                <Label>Current Role</Label>
                <Input value={currentDesignation} onChange={(e) => setCurrentDesignation(e.target.value)} />
              </div>
              <div>
                <Label>Location</Label>
                <Input value={currentLocation} onChange={(e) => setCurrentLocation(e.target.value)} />
              </div>
            </div>
            <div className="grid grid-cols-4 gap-3">
              <div>
                <Label>Total Exp</Label>
                <Input min="0" required step="0.5" type="number" value={totalExperience} onChange={(e) => setTotalExperience(e.target.value)} />
              </div>
              <div>
                <Label>Rel Exp</Label>
                <Input min="0" required step="0.5" type="number" value={relevantExperience} onChange={(e) => setRelevantExperience(e.target.value)} />
              </div>
              <div>
                <Label>Expected CTC</Label>
                <Input min="0" type="number" value={expectedSalary} onChange={(e) => setExpectedSalary(e.target.value)} />
              </div>
              <div>
                <Label>Source</Label>
                <select
                  className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-2 text-sm"
                  value={candSource}
                  onChange={(e) => setCandSource(e.target.value as CandidateSource)}
                >
                  <option value="LINKEDIN">LinkedIn</option>
                  <option value="REFERRAL">Referral</option>
                  <option value="DIRECT_APPLICATION">Direct</option>
                  <option value="JOB_PORTAL">Job Portal</option>
                  <option value="CONSULTANCY">Consultancy</option>
                  <option value="CAMPUS">Campus</option>
                </select>
              </div>
            </div>
            <div>
              <Label>Skills (comma-separated)</Label>
              <Input required value={skills} onChange={(e) => setSkills(e.target.value)} />
            </div>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => setCreateOpen(false)}>
                Cancel
              </Button>
              <Button disabled={saveCandidateMutation.isPending} type="submit">
                {saveCandidateMutation.isPending ? "Saving..." : "Save Candidate"}
              </Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>

      <Dialog
        open={Boolean(applyCandidate)}
        onOpenChange={(open) => {
          if (!open) setApplyCandidate(null);
        }}
      >
        <DialogContent className="max-w-md">
          <DialogHeader>
            <DialogTitle>Associate with Open Job</DialogTitle>
            <DialogDescription>
              Create a recruitment application for {applyCandidate?.fullName}.
            </DialogDescription>
          </DialogHeader>
          <form className="space-y-4" onSubmit={handleApplySubmit}>
            <div>
              <Label>Open Job Requisition</Label>
              <select
                className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                required
                value={applyJobId}
                onChange={(e) => setApplyJobId(e.target.value)}
              >
                <option value="">Select open requisition...</option>
                {(openJobsQuery.data?.items ?? []).map((j) => (
                  <option key={j.id} value={j.id}>
                    {j.jobCode} — {j.jobTitle} ({j.remainingVacancies} left)
                  </option>
                ))}
              </select>
            </div>
            <div>
              <Label>Screening Notes</Label>
              <Input
                placeholder="Initial profile notes..."
                value={screeningNotes}
                onChange={(e) => setScreeningNotes(e.target.value)}
              />
            </div>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => setApplyCandidate(null)}>
                Cancel
              </Button>
              <Button disabled={createAppMutation.isPending} type="submit">
                Submit Application
              </Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>

      <Dialog
        open={Boolean(historyCandidate)}
        onOpenChange={(open) => {
          if (!open) setHistoryCandidate(null);
        }}
      >
        <DialogContent className="max-w-lg">
          <DialogHeader>
            <DialogTitle>Applications — {historyCandidate?.fullName}</DialogTitle>
            <DialogDescription>Complete job application history preserved across cycles.</DialogDescription>
          </DialogHeader>
          <div className="space-y-2">
            {historyApps.length === 0 ? (
              <p className="text-sm text-muted-foreground">No job applications associated yet.</p>
            ) : (
              historyApps.map((app) => (
                <div key={app.id} className="flex items-center justify-between rounded-xl border border-border p-3 text-sm">
                  <div>
                    <div className="font-semibold text-foreground">
                      {app.jobTitle} ({app.jobCode})
                    </div>
                    <div className="text-xs text-muted-foreground">
                      Applied {app.applicationDate} • {app.departmentName}
                    </div>
                  </div>
                  <Badge variant={getStageVariant(app.currentStage)}>{formatStageLabel(app.currentStage)}</Badge>
                </div>
              ))
            )}
          </div>
        </DialogContent>
      </Dialog>
    </Card>
  );
}
