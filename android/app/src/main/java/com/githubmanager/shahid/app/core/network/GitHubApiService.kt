package com.githubmanager.shahid.app.core.network

import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming
import retrofit2.http.Url

interface GitHubApiService {
    // Auth & User
    @GET("user")
    suspend fun getAuthenticatedUser(
        @Header("Authorization") authHeader: String? = null,
        @Header("X-Skip-Session-Expire") skipExpire: String? = null
    ): Response<GitHubUser>

    // Repositories
    @GET("user/repos")
    suspend fun listUserRepos(
        @Query("sort") sort: String = "updated",
        @Query("direction") direction: String = "desc",
        @Query("per_page") perPage: Int = 30,
        @Query("page") page: Int = 1,
        @Query("affiliation") affiliation: String = "owner,collaborator,organization_member"
    ): Response<List<GitHubRepo>>

    @POST("user/repos")
    suspend fun createRepo(@Body request: CreateRepoRequest): Response<GitHubRepo>

    @GET("repos/{owner}/{repo}")
    suspend fun getRepo(@Path("owner") owner: String, @Path("repo") repo: String): Response<GitHubRepo>

    @PATCH("repos/{owner}/{repo}")
    suspend fun updateRepo(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body request: UpdateRepoRequest
    ): Response<GitHubRepo>

    @PUT("repos/{owner}/{repo}/topics")
    suspend fun replaceTopics(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body request: TopicsRequest
    ): Response<TopicsRequest>

    @DELETE("repos/{owner}/{repo}")
    suspend fun deleteRepo(@Path("owner") owner: String, @Path("repo") repo: String): Response<Unit>

    @POST("repos/{owner}/{repo}/forks")
    suspend fun forkRepo(@Path("owner") owner: String, @Path("repo") repo: String): Response<GitHubRepo>

    @Streaming
    @GET("repos/{owner}/{repo}/zipball/{ref}")
    suspend fun downloadZipball(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("ref") ref: String
    ): Response<ResponseBody>

    // Contents
    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getDirectoryContents(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String = "",
        @Query("ref") ref: String? = null
    ): Response<List<RepoContentItem>>

    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getFileContent(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Query("ref") ref: String? = null
    ): Response<RepoContentItem>

    @PUT("repos/{owner}/{repo}/contents/{path}")
    suspend fun createOrUpdateFile(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Body request: PutFileRequest
    ): Response<PutFileResponse>

    @retrofit2.http.HTTP(method = "DELETE", path = "repos/{owner}/{repo}/contents/{path}", hasBody = true)
    suspend fun deleteFile(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Body request: DeleteFileRequest
    ): Response<Unit>

    // Branches & Refs
    @GET("repos/{owner}/{repo}/branches")
    suspend fun listBranches(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 50,
        @Query("page") page: Int = 1
    ): Response<List<GitBranch>>

    @POST("repos/{owner}/{repo}/git/refs")
    suspend fun createRef(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body request: CreateRefRequest
    ): Response<GitRef>

    @DELETE("repos/{owner}/{repo}/git/refs/heads/{branch}")
    suspend fun deleteBranch(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("branch", encoded = true) branch: String
    ): Response<Unit>

    @GET("repos/{owner}/{repo}/compare/{base}...{head}")
    suspend fun compareBranches(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("base") base: String,
        @Path("head") head: String
    ): Response<BranchComparison>

    @GET("repos/{owner}/{repo}/branches/{branch}/protection")
    suspend fun getBranchProtection(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("branch", encoded = true) branch: String
    ): Response<BranchProtection>

    // Commits
    @GET("repos/{owner}/{repo}/commits")
    suspend fun listCommits(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("sha") sha: String? = null,
        @Query("path") path: String? = null,
        @Query("per_page") perPage: Int = 30,
        @Query("page") page: Int = 1
    ): Response<List<GitCommitItem>>

    @GET("repos/{owner}/{repo}/commits/{sha}")
    suspend fun getCommit(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("sha") sha: String
    ): Response<GitCommitItem>

    // Actions, Runs, Jobs, Logs, Artifacts
    @GET("repos/{owner}/{repo}/actions/workflows")
    suspend fun listWorkflows(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<WorkflowsResponse>

    @POST("repos/{owner}/{repo}/actions/workflows/{workflow_id}/dispatches")
    suspend fun dispatchWorkflow(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("workflow_id") workflowId: String,
        @Body request: WorkflowDispatchRequest
    ): Response<Unit>

    @GET("repos/{owner}/{repo}/actions/runs")
    suspend fun listWorkflowRuns(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 25,
        @Query("page") page: Int = 1
    ): Response<WorkflowRunsResponse>

    @GET("repos/{owner}/{repo}/actions/runs/{run_id}")
    suspend fun getWorkflowRun(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("run_id") runId: Long
    ): Response<WorkflowRun>

    @GET("repos/{owner}/{repo}/actions/runs/{run_id}/jobs")
    suspend fun getWorkflowRunJobs(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("run_id") runId: Long
    ): Response<WorkflowJobsResponse>

    @GET("repos/{owner}/{repo}/actions/jobs/{job_id}/logs")
    suspend fun getJobLogs(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("job_id") jobId: Long
    ): Response<ResponseBody>

    @POST("repos/{owner}/{repo}/actions/runs/{run_id}/rerun")
    suspend fun rerunWorkflow(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("run_id") runId: Long
    ): Response<Unit>

    @POST("repos/{owner}/{repo}/actions/runs/{run_id}/cancel")
    suspend fun cancelWorkflowRun(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("run_id") runId: Long
    ): Response<Unit>

    @GET("repos/{owner}/{repo}/actions/runs/{run_id}/artifacts")
    suspend fun listRunArtifacts(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("run_id") runId: Long
    ): Response<ArtifactsResponse>

    @Streaming
    @GET
    suspend fun downloadFileByUrl(@Url url: String): Response<ResponseBody>

    // Releases
    @GET("repos/{owner}/{repo}/releases")
    suspend fun listReleases(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): Response<List<GitHubRelease>>

    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun getLatestRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<GitHubRelease>

    @POST("repos/{owner}/{repo}/releases")
    suspend fun createRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body request: CreateReleaseRequest
    ): Response<GitHubRelease>

    @PATCH("repos/{owner}/{repo}/releases/{release_id}")
    suspend fun updateRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("release_id") releaseId: Long,
        @Body request: CreateReleaseRequest
    ): Response<GitHubRelease>

    @DELETE("repos/{owner}/{repo}/releases/{release_id}")
    suspend fun deleteRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("release_id") releaseId: Long
    ): Response<Unit>

    @POST
    suspend fun uploadReleaseAsset(
        @Url uploadUrl: String,
        @Header("Content-Type") contentType: String,
        @Body body: RequestBody
    ): Response<ReleaseAsset>

    // Collaborators
    @GET("repos/{owner}/{repo}/collaborators")
    suspend fun listCollaborators(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<List<GitHubUser>>

    @PUT("repos/{owner}/{repo}/collaborators/{username}")
    suspend fun addCollaborator(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("username") username: String,
        @Body request: CollaboratorInviteRequest
    ): Response<Unit>

    @DELETE("repos/{owner}/{repo}/collaborators/{username}")
    suspend fun removeCollaborator(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("username") username: String
    ): Response<Unit>

    // Issues & Comments
    @GET("repos/{owner}/{repo}/issues")
    suspend fun listIssues(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("state") state: String = "all",
        @Query("per_page") perPage: Int = 30,
        @Query("page") page: Int = 1
    ): Response<List<GitHubIssue>>

    @POST("repos/{owner}/{repo}/issues")
    suspend fun createIssue(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body request: CreateIssueRequest
    ): Response<GitHubIssue>

    @PATCH("repos/{owner}/{repo}/issues/{issue_number}")
    suspend fun updateIssue(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("issue_number") issueNumber: Int,
        @Body request: UpdateIssueRequest
    ): Response<GitHubIssue>

    @GET("repos/{owner}/{repo}/issues/{issue_number}/comments")
    suspend fun listIssueComments(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("issue_number") issueNumber: Int
    ): Response<List<IssueComment>>

    @POST("repos/{owner}/{repo}/issues/{issue_number}/comments")
    suspend fun createIssueComment(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("issue_number") issueNumber: Int,
        @Body request: CreateCommentRequest
    ): Response<IssueComment>

    // Pull Requests
    @GET("repos/{owner}/{repo}/pulls")
    suspend fun listPullRequests(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("state") state: String = "open",
        @Query("per_page") perPage: Int = 30,
        @Query("page") page: Int = 1
    ): Response<List<GitHubPullRequest>>

    @GET("repos/{owner}/{repo}/pulls/{pull_number}/files")
    suspend fun listPullFiles(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("pull_number") pullNumber: Int
    ): Response<List<CommitFileDiff>>

    @GET("repos/{owner}/{repo}/pulls/{pull_number}/reviews")
    suspend fun listPullReviews(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("pull_number") pullNumber: Int
    ): Response<List<PullReview>>

    @POST("repos/{owner}/{repo}/pulls/{pull_number}/reviews")
    suspend fun createPullReview(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("pull_number") pullNumber: Int,
        @Body request: CreatePullReviewRequest
    ): Response<PullReview>

    @PUT("repos/{owner}/{repo}/pulls/{pull_number}/merge")
    suspend fun mergePullRequest(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("pull_number") pullNumber: Int,
        @Body request: MergePullRequest
    ): Response<MergeResult>

    // Secrets & Variables
    @GET("repos/{owner}/{repo}/actions/secrets/public-key")
    suspend fun getRepoPublicKey(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<PublicKeyResponse>

    @GET("repos/{owner}/{repo}/actions/secrets")
    suspend fun listRepoSecrets(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<RepoSecretsResponse>

    @PUT("repos/{owner}/{repo}/actions/secrets/{secret_name}")
    suspend fun putRepoSecret(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("secret_name") secretName: String,
        @Body request: PutSecretRequest
    ): Response<Unit>

    @DELETE("repos/{owner}/{repo}/actions/secrets/{secret_name}")
    suspend fun deleteRepoSecret(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("secret_name") secretName: String
    ): Response<Unit>

    @GET("repos/{owner}/{repo}/actions/variables")
    suspend fun listRepoVariables(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<RepoVariablesResponse>

    @POST("repos/{owner}/{repo}/actions/variables")
    suspend fun createRepoVariable(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body request: CreateVariableRequest
    ): Response<Unit>

    @PATCH("repos/{owner}/{repo}/actions/variables/{name}")
    suspend fun updateRepoVariable(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("name") name: String,
        @Body request: CreateVariableRequest
    ): Response<Unit>

    @DELETE("repos/{owner}/{repo}/actions/variables/{name}")
    suspend fun deleteRepoVariable(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("name") name: String
    ): Response<Unit>

    // Security Alerts
    @GET("repos/{owner}/{repo}/dependabot/alerts")
    suspend fun listDependabotAlerts(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<List<DependabotAlert>>

    @GET("repos/{owner}/{repo}/code-scanning/alerts")
    suspend fun listCodeScanningAlerts(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<List<CodeScanningAlert>>

    @GET("repos/{owner}/{repo}/secret-scanning/alerts")
    suspend fun listSecretScanningAlerts(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<List<SecretScanningAlert>>

    // Orgs & Teams
    @GET("user/orgs")
    suspend fun listUserOrgs(): Response<List<GitHubOrg>>

    @GET("orgs/{org}/repos")
    suspend fun listOrgRepos(@Path("org") org: String): Response<List<GitHubRepo>>

    @GET("orgs/{org}/teams")
    suspend fun listOrgTeams(@Path("org") org: String): Response<List<GitHubTeam>>

    // SSH & GPG Keys
    @GET("user/keys")
    suspend fun listSshKeys(): Response<List<UserSshKey>>

    @POST("user/keys")
    suspend fun addSshKey(@Body request: CreateSshKeyRequest): Response<UserSshKey>

    @DELETE("user/keys/{key_id}")
    suspend fun deleteSshKey(@Path("key_id") keyId: Long): Response<Unit>

    @GET("user/gpg_keys")
    suspend fun listGpgKeys(): Response<List<UserGpgKey>>

    @POST("user/gpg_keys")
    suspend fun addGpgKey(@Body request: CreateGpgKeyRequest): Response<UserGpgKey>

    @DELETE("user/gpg_keys/{key_id}")
    suspend fun deleteGpgKey(@Path("key_id") keyId: Long): Response<Unit>

    // Webhooks & Rulesets
    @GET("repos/{owner}/{repo}/hooks")
    suspend fun listWebhooks(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<List<RepoWebhook>>

    @POST("repos/{owner}/{repo}/hooks")
    suspend fun createWebhook(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body request: CreateWebhookRequest
    ): Response<RepoWebhook>

    @PATCH("repos/{owner}/{repo}/hooks/{hook_id}")
    suspend fun updateWebhook(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("hook_id") hookId: Long,
        @Body request: CreateWebhookRequest
    ): Response<RepoWebhook>

    @DELETE("repos/{owner}/{repo}/hooks/{hook_id}")
    suspend fun deleteWebhook(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("hook_id") hookId: Long
    ): Response<Unit>

    @POST("repos/{owner}/{repo}/hooks/{hook_id}/tests")
    suspend fun testWebhook(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("hook_id") hookId: Long
    ): Response<Unit>

    @GET("repos/{owner}/{repo}/rulesets")
    suspend fun listRulesets(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<List<RepoRuleset>>

    // Packages
    @GET("user/packages")
    suspend fun listPackages(@Query("package_type") packageType: String = "maven"): Response<List<GitHubPackage>>

    @GET("user/packages/{package_type}/{package_name}/versions")
    suspend fun listPackageVersions(
        @Path("package_type") packageType: String,
        @Path("package_name") packageName: String
    ): Response<List<PackageVersion>>

    // Environments & Deployments
    @GET("repos/{owner}/{repo}/environments")
    suspend fun listEnvironments(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<EnvironmentsResponse>

    @GET("repos/{owner}/{repo}/deployments")
    suspend fun listDeployments(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<List<RepoDeployment>>

    // Insights & Tags
    @GET("repos/{owner}/{repo}/traffic/views")
    suspend fun getTrafficViews(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<TrafficViewsResponse>

    @GET("repos/{owner}/{repo}/traffic/clones")
    suspend fun getTrafficClones(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<TrafficClonesResponse>

    @GET("repos/{owner}/{repo}/contributors")
    suspend fun listContributors(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<List<ContributorItem>>

    @GET("repos/{owner}/{repo}/tags")
    suspend fun listTags(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<List<RepoTag>>

    // Pages
    @GET("repos/{owner}/{repo}/pages")
    suspend fun getPagesInfo(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<PagesInfo>

    @POST("repos/{owner}/{repo}/pages/builds")
    suspend fun triggerPagesBuild(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<PagesBuildTriggerResponse>

    // Gists
    @GET("gists")
    suspend fun listGists(@Query("per_page") perPage: Int = 30, @Query("page") page: Int = 1): Response<List<GitHubGist>>

    @POST("gists")
    suspend fun createGist(@Body request: CreateGistRequest): Response<GitHubGist>

    @PATCH("gists/{gist_id}")
    suspend fun updateGist(@Path("gist_id") gistId: String, @Body request: CreateGistRequest): Response<GitHubGist>

    @DELETE("gists/{gist_id}")
    suspend fun deleteGist(@Path("gist_id") gistId: String): Response<Unit>

    // Notifications & Code Search
    @GET("notifications")
    suspend fun listNotifications(
        @Query("all") all: Boolean = false,
        @Query("per_page") perPage: Int = 30,
        @Query("page") page: Int = 1
    ): Response<List<GitHubNotification>>

    @PATCH("notifications/threads/{thread_id}")
    suspend fun markNotificationRead(@Path("thread_id") threadId: String): Response<Unit>

    @GET("search/code")
    suspend fun searchCode(
        @Query("q") query: String,
        @Query("per_page") perPage: Int = 30,
        @Query("page") page: Int = 1
    ): Response<CodeSearchResponse>

    // GraphQL (for Projects v2, Discussions, File Blame)
    @POST("graphql")
    suspend fun executeGraphQl(@Body request: GraphQlRequest): Response<ResponseBody>
}
