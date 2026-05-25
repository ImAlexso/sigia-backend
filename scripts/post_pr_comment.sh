#!/usr/bin/env bash
set -euo pipefail

command -v jq >/dev/null 2>&1 || { echo "jq is required but not installed"; exit 1; }

: "${SYSTEM_ACCESSTOKEN:?SYSTEM_ACCESSTOKEN is required}"
: "${PIPELINE_WORKSPACE:?PIPELINE_WORKSPACE is required}"
: "${PR_ID:?PR_ID is required}"
: "${REPO_ID:?REPO_ID is required}"
: "${PROJECT:?PROJECT is required}"
: "${ORG_URL:?ORG_URL is required}"
: "${COMMENT_TYPE:?COMMENT_TYPE is required}"
: "${SUMMARY_ARTIFACT:?SUMMARY_ARTIFACT is required}"
: "${SUMMARY_FILE_NAME:?SUMMARY_FILE_NAME is required}"

SUMMARY_FILE="${PIPELINE_WORKSPACE}/${SUMMARY_ARTIFACT}/${SUMMARY_FILE_NAME}"

echo "Comment type: $COMMENT_TYPE"
echo "Using summary file: $SUMMARY_FILE"

if [ ! -f "$SUMMARY_FILE" ]; then
  echo "Summary file not found: $SUMMARY_FILE"
  exit 1
fi

TEXT=$(cat "$SUMMARY_FILE")

case "$COMMENT_TYPE" in
  terraform)
    TITLE="Terraform plan result"
    if [ -n "${COMMENT_CONTEXT:-}" ]; then
      TITLE="${TITLE} for **${COMMENT_CONTEXT}**"
    fi
    BODY="### ${TITLE}

\`\`\`text
${TEXT}
\`\`\`"
    ;;
  backend)
    TITLE="Backend pipeline result"
    if [ -n "${COMMENT_CONTEXT:-}" ]; then
      TITLE="${TITLE} for **${COMMENT_CONTEXT}**"
    fi
    BODY="### ${TITLE}

\`\`\`text
${TEXT}
\`\`\`"
    ;;
  *)
    echo "Unsupported COMMENT_TYPE: $COMMENT_TYPE"
    exit 1
    ;;
esac

CONTENT=$(jq -n \
  --arg body "$BODY" \
  '{
    comments: [
      {
        parentCommentId: 0,
        content: $body,
        commentType: 1
      }
    ],
    status: 1
  }')

ENCODED_PROJECT=$(jq -nr --arg v "$PROJECT" '$v|@uri')

API_URL="${ORG_URL}${ENCODED_PROJECT}/_apis/git/repositories/${REPO_ID}/pullRequests/${PR_ID}/threads?api-version=7.1-preview.1"

echo "Posting PR comment to: $API_URL"

RESPONSE_FILE=$(mktemp)
HTTP_CODE=$(curl -sS -o "$RESPONSE_FILE" -w "%{http_code}" \
  -X POST \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $SYSTEM_ACCESSTOKEN" \
  -d "$CONTENT" \
  "$API_URL")

if [ "$HTTP_CODE" -lt 200 ] || [ "$HTTP_CODE" -ge 300 ]; then
  echo "Failed to post PR comment. HTTP $HTTP_CODE"
  cat "$RESPONSE_FILE"
  rm -f "$RESPONSE_FILE"
  exit 1
fi

echo "PR comment posted successfully."
rm -f "$RESPONSE_FILE"