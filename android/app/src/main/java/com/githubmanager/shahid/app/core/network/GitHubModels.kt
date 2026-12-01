package com.githubmanager.shahid.app.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GitHubUser(
    val id: Long = 0L,
    val login: String = "",
    val name: String? = null,
    @SerialName("avatar_url") val avatarUrl: String = "",
    val email: String? = null,
    val bio: String? = null,
    @SerialName("public_repos") val publicRepos: Int = 0,
    val followers: Int = 0,
    val following: Int = 0
)

@Serializable
data class GitHubRepo(
    val id: Long = 0L,
    val name: String = "",
    @SerialName("full_name") val fullName: String = "",
    val owner: GitHubUser = GitHubUser(),
    val description: String? = null,
    val private: Boolean = false,
    val archived: Boolean = false,
    val fork: Boolean = false,
    @SerialName("default_branch") val defaultBranch: String = "main",
    val language: String? = null,
    @SerialName("stargazers_count") val stargazersCount: Int = 0,
    @SerialName("forks_count") val forksCount: Int = 0,
    @SerialName("open_issues_count") val openIssuesCount: Int = 0,
    @SerialName("updated_at") val updatedAt: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val topics: List<String> = emptyList(),
    @SerialName("has_pages") val hasPages: Boolean = false,
    @SerialName("has_wiki") val hasWiki: Boolean = true
)

@Serializable
data class CreateRepoRequest(
    val name: String,
    val description: String = "",
    val private: Boolean = false,
    @SerialName("auto_init") val autoInit: Boolean = true,
    @SerialName("gitignore_template") val gitignoreTemplate: String? = null,
    @SerialName("license_template") val licenseTemplate: String? = null
)

@Serializable
data class UpdateRepoRequest(
    val name: String? = null,
    val description: String? = null,
    val private: Boolean? = null,
    val archived: Boolean? = null,
    @SerialName("default_branch") val defaultBranch: String? = null
)

@Serializable
data class TopicsRequest(val names: List<String>)

@Serializable
data class RepoContentItem(
    val name: String = "",
    val path: String = "",
    val sha: String = "",
    val size: Long = 0L,
    val type: String = "file", // "file", "dir", "symlink"
    val content: String? = null,
    val encoding: String? = null,
    @SerialName("download_url") val downloadUrl: String? = null,
    @SerialName("html_url") val htmlUrl: String? = null
)

@Serializable
data class CommitAuthorInfo(val name: String, val email: String)

@Serializable
data class PutFileRequest(
    val message: String,
    val content: String, // Base64
    val branch: String,
    val sha: String? = null,
    val committer: CommitAuthorInfo? = null,
    val author: CommitAuthorInfo? = null
)

@Serializable
data class DeleteFileRequest(
    val message: String,
    val sha: String,
    val branch: String,
    val committer: CommitAuthorInfo? = null
)

@Serializable
data class PutFileResponse(
    val content: RepoContentItem? = null,
    val commit: CommitSummary? = null
)

@Serializable
data class GitBranch(
    val name: String = "",
    val protected: Boolean = false,
    val commit: BranchCommitRef = BranchCommitRef()
)

@Serializable
data class BranchCommitRef(val sha: String = "", val url: String = "")

@Serializable
data class GitRef(
    val ref: String = "",
    @SerialName("object") val obj: GitRefObject = GitRefObject()
)

@Serializable
data class GitRefObject(val sha: String = "", val type: String = "")

@Serializable
data class CreateRefRequest(val ref: String, val sha: String)

@Serializable
data class BranchComparison(
    val status: String = "",
    @SerialName("ahead_by") val aheadBy: Int = 0,
    @SerialName("behind_by") val behindBy: Int = 0,
    @SerialName("total_commits") val totalCommits: Int = 0,
    val commits: List<GitCommitItem> = emptyList(),
    val files: List<CommitFileDiff> = emptyList()
)

@Serializable
data class BranchProtection(
    @SerialName("enforce_admins") val enforceAdmins: EnabledFlag? = null,
    @SerialName("required_pull_request_reviews") val requiredReviews: RequiredReviews? = null
)

@Serializable
data class EnabledFlag(val enabled: Boolean = false)

@Serializable
data class RequiredReviews(
    @SerialName("required_approving_review_count") val requiredApprovingReviewCount: Int = 0
)

@Serializable
data class CommitSummary(
    val sha: String = "",
    val message: String = "",
    val author: CommitPerson? = null
)

@Serializable
data class CommitPerson(
    val name: String = "",
    val email: String = "",
    val date: String = ""
)

@Serializable
data class CommitDetailInner(
    val message: String = "",
    val author: CommitPerson = CommitPerson(),
    val committer: CommitPerson = CommitPerson()
)

@Serializable
data class GitCommitItem(
    val sha: String = "",
    val commit: CommitDetailInner = CommitDetailInner(),
    val author: GitHubUser? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    val files: List<CommitFileDiff> = emptyList()
)

@Serializable
data class CommitFileDiff(
    val filename: String = "",
    val status: String = "",
    val additions: Int = 0,
    val deletions: Int = 0,
    val changes: Int = 0,
    val patch: String? = null
)

@Serializable
data class WorkflowsResponse(
    @SerialName("total_count") val totalCount: Int = 0,
    val workflows: List<WorkflowItem> = emptyList()
)

@Serializable
data class WorkflowItem(
    val id: Long = 0L,
    val name: String = "",
    val path: String = "",
    val state: String = "",
    @SerialName("html_url") val htmlUrl: String = ""
)

@Serializable
data class WorkflowDispatchRequest(
    val ref: String,
    val inputs: Map<String, String> = emptyMap()
)

@Serializable
data class WorkflowRunsResponse(
    @SerialName("total_count") val totalCount: Int = 0,
    @SerialName("workflow_runs") val workflowRuns: List<WorkflowRun> = emptyList()
)

@Serializable
data class WorkflowRun(
    val id: Long = 0L,
    val name: String? = null,
    @SerialName("display_title") val displayTitle: String? = null,
    @SerialName("head_branch") val headBranch: String? = null,
    val status: String = "",
    val conclusion: String? = null,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("run_number") val runNumber: Int = 0
)

@Serializable
data class WorkflowJobsResponse(
    @SerialName("total_count") val totalCount: Int = 0,
    val jobs: List<WorkflowJob> = emptyList()
)

@Serializable
data class WorkflowJob(
    val id: Long = 0L,
    val name: String = "",
    val status: String = "",
    val conclusion: String? = null,
    val steps: List<WorkflowStep> = emptyList()
)

@Serializable
data class WorkflowStep(
    val name: String = "",
    val status: String = "",
    val conclusion: String? = null,
    val number: Int = 0
)

@Serializable
data class ArtifactsResponse(
    @SerialName("total_count") val totalCount: Int = 0,
    val artifacts: List<WorkflowArtifact> = emptyList()
)

@Serializable
data class WorkflowArtifact(
    val id: Long = 0L,
    val name: String = "",
    @SerialName("size_in_bytes") val sizeInBytes: Long = 0L,
    @SerialName("archive_download_url") val archiveDownloadUrl: String = "",
    val expired: Boolean = false,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class GitHubRelease(
    val id: Long = 0L,
    @SerialName("tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("upload_url") val uploadUrl: String = "",
    val assets: List<ReleaseAsset> = emptyList()
)

@Serializable
data class ReleaseAsset(
    val id: Long = 0L,
    val name: String = "",
    val size: Long = 0L,
    @SerialName("download_count") val downloadCount: Int = 0,
    @SerialName("browser_download_url") val browserDownloadUrl: String = ""
)

@Serializable
data class CreateReleaseRequest(
    @SerialName("tag_name") val tagName: String,
    @SerialName("target_commitish") val targetCommitish: String? = null,
    val name: String,
    val body: String,
    val draft: Boolean = false,
    val prerelease: Boolean = false
)

@Serializable
data class GitHubIssue(
    val id: Long = 0L,
    val number: Int = 0,
    val title: String = "",
    val body: String? = null,
    val state: String = "open",
    val user: GitHubUser = GitHubUser(),
    val labels: List<GitHubLabel> = emptyList(),
    val assignees: List<GitHubUser> = emptyList(),
    val comments: Int = 0,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("pull_request") val pullRequestRef: PullRequestMarker? = null
)

@Serializable
data class PullRequestMarker(val url: String = "")

@Serializable
data class GitHubLabel(
    val id: Long = 0L,
    val name: String = "",
    val color: String = "58A6FF"
)

@Serializable
data class CreateIssueRequest(
    val title: String,
    val body: String = "",
    val labels: List<String> = emptyList(),
    val assignees: List<String> = emptyList()
)

@Serializable
data class UpdateIssueRequest(
    val title: String? = null,
    val body: String? = null,
    val state: String? = null
)

@Serializable
data class IssueComment(
    val id: Long = 0L,
    val body: String = "",
    val user: GitHubUser = GitHubUser(),
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class CreateCommentRequest(val body: String)

@Serializable
data class GitHubPullRequest(
    val id: Long = 0L,
    val number: Int = 0,
    val title: String = "",
    val body: String? = null,
    val state: String = "open",
    val user: GitHubUser = GitHubUser(),
    val head: PullBranchRef = PullBranchRef(),
    val base: PullBranchRef = PullBranchRef(),
    val mergeable: Boolean? = null,
    val merged: Boolean = false,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
    @SerialName("html_url") val htmlUrl: String = ""
)

@Serializable
data class PullBranchRef(val ref: String = "", val sha: String = "")

@Serializable
data class PullReview(
    val id: Long = 0L,
    val user: GitHubUser = GitHubUser(),
    val body: String = "",
    val state: String = "",
    @SerialName("submitted_at") val submittedAt: String? = null
)

@Serializable
data class CreatePullReviewRequest(
    val body: String,
    val event: String // APPROVE, REQUEST_CHANGES, COMMENT
)

@Serializable
data class MergePullRequest(
    @SerialName("commit_title") val commitTitle: String? = null,
    @SerialName("merge_method") val mergeMethod: String = "merge"
)

@Serializable
data class MergeResult(val sha: String = "", val merged: Boolean = false, val message: String = "")

@Serializable
data class PublicKeyResponse(
    @SerialName("key_id") val keyId: String = "",
    val key: String = ""
)

@Serializable
data class RepoSecretsResponse(
    @SerialName("total_count") val totalCount: Int = 0,
    val secrets: List<RepoSecretItem> = emptyList()
)

@Serializable
data class RepoSecretItem(
    val name: String = "",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class PutSecretRequest(
    @SerialName("encrypted_value") val encryptedValue: String,
    @SerialName("key_id") val keyId: String
)

@Serializable
data class RepoVariablesResponse(
    @SerialName("total_count") val totalCount: Int = 0,
    val variables: List<RepoVariableItem> = emptyList()
)

@Serializable
data class RepoVariableItem(
    val name: String = "",
    val value: String = "",
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class CreateVariableRequest(val name: String, val value: String)

@Serializable
data class DependabotAlert(
    val number: Int = 0,
    val state: String = "",
    @SerialName("security_advisory") val advisory: SecurityAdvisory = SecurityAdvisory(),
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class SecurityAdvisory(
    val summary: String = "",
    val severity: String = "medium"
)

@Serializable
data class CodeScanningAlert(
    val number: Int = 0,
    val state: String = "",
    val rule: CodeScanningRule = CodeScanningRule(),
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class CodeScanningRule(
    val id: String = "",
    val severity: String? = "warning",
    val description: String = ""
)

@Serializable
data class SecretScanningAlert(
    val number: Int = 0,
    val state: String = "",
    @SerialName("secret_type_display_name") val secretTypeDisplayName: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class GitHubOrg(
    val id: Long = 0L,
    val login: String = "",
    @SerialName("avatar_url") val avatarUrl: String = "",
    val description: String? = null
)

@Serializable
data class GitHubTeam(
    val id: Long = 0L,
    val name: String = "",
    val slug: String = "",
    val permission: String = "",
    val description: String? = null
)

@Serializable
data class UserSshKey(
    val id: Long = 0L,
    val title: String = "",
    val key: String = "",
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class CreateSshKeyRequest(val title: String, val key: String)

@Serializable
data class UserGpgKey(
    val id: Long = 0L,
    @SerialName("key_id") val keyId: String = "",
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class CreateGpgKeyRequest(@SerialName("armored_public_key") val armoredPublicKey: String)

@Serializable
data class RepoWebhook(
    val id: Long = 0L,
    val active: Boolean = true,
    val events: List<String> = emptyList(),
    val config: WebhookConfig = WebhookConfig()
)

@Serializable
data class WebhookConfig(
    val url: String = "",
    @SerialName("content_type") val contentType: String = "json",
    val secret: String? = null
)

@Serializable
data class CreateWebhookRequest(
    val name: String = "web",
    val active: Boolean = true,
    val events: List<String> = listOf("push"),
    val config: WebhookConfig
)

@Serializable
data class RepoRuleset(
    val id: Long = 0L,
    val name: String = "",
    val target: String = "",
    val enforcement: String = ""
)

@Serializable
data class GitHubPackage(
    val id: Long = 0L,
    val name: String = "",
    @SerialName("package_type") val packageType: String = "",
    val visibility: String = "",
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class PackageVersion(
    val id: Long = 0L,
    val name: String = "",
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class EnvironmentsResponse(
    @SerialName("total_count") val totalCount: Int = 0,
    val environments: List<RepoEnvironment> = emptyList()
)

@Serializable
data class RepoEnvironment(
    val id: Long = 0L,
    val name: String = "",
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class RepoDeployment(
    val id: Long = 0L,
    val environment: String = "",
    val ref: String = "",
    val description: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class TrafficViewsResponse(
    val count: Int = 0,
    val uniques: Int = 0
)

@Serializable
data class TrafficClonesResponse(
    val count: Int = 0,
    val uniques: Int = 0
)

@Serializable
data class ContributorItem(
    val login: String = "",
    @SerialName("avatar_url") val avatarUrl: String = "",
    val contributions: Int = 0
)

@Serializable
data class RepoTag(
    val name: String = "",
    val commit: BranchCommitRef = BranchCommitRef()
)

@Serializable
data class GitHubGist(
    val id: String = "",
    val description: String? = null,
    val public: Boolean = false,
    @SerialName("updated_at") val updatedAt: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val files: Map<String, GistFile> = emptyMap()
)

@Serializable
data class GistFile(
    val filename: String = "",
    val language: String? = null,
    val content: String? = null
)

@Serializable
data class CreateGistRequest(
    val description: String,
    val public: Boolean,
    val files: Map<String, GistFileInput>
)

@Serializable
data class GistFileInput(val content: String)

@Serializable
data class GitHubNotification(
    val id: String = "",
    val unread: Boolean = true,
    val reason: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
    val subject: NotificationSubject = NotificationSubject(),
    val repository: GitHubRepo = GitHubRepo()
)

@Serializable
data class NotificationSubject(
    val title: String = "",
    val type: String = ""
)

@Serializable
data class CodeSearchResponse(
    @SerialName("total_count") val totalCount: Int = 0,
    val items: List<CodeSearchItem> = emptyList()
)

@Serializable
data class CodeSearchItem(
    val name: String = "",
    val path: String = "",
    val sha: String = "",
    @SerialName("html_url") val htmlUrl: String = ""
)

@Serializable
data class PagesInfo(
    val status: String? = null,
    @SerialName("html_url") val htmlUrl: String? = null,
    val source: PagesSource? = null
)

@Serializable
data class PagesSource(val branch: String = "", val path: String = "/")

@Serializable
data class PagesBuildTriggerResponse(val status: String = "", val url: String = "")

@Serializable
data class CollaboratorInviteRequest(val permission: String = "push")

@Serializable
data class GraphQlRequest(val query: String, val variables: Map<String, String> = emptyMap())
