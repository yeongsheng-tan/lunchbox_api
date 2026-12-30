#!/bin/bash

echo "🚀 Testing LunchboxAPI server at localhost:4000..."

# Test if server is responding
echo "📡 Checking if server is responding..."
if http --ignore-stdin -h :4000 | head -1 | grep -q "200"; then
    echo "✅ Server is responding with HTTP 200"
else
    echo "❌ Server is not responding properly"
    exit 1
fi

# Test the index page content
echo "📄 Checking index page content..."
response=$(http --ignore-stdin -b :4000)

if echo "$response" | grep -q "Phoenix"; then
    echo "✅ Phoenix branding found in page"
else
    echo "⚠️  Phoenix branding not found"
fi

if echo "$response" | grep -q "app.css"; then
    echo "✅ CSS file reference found"
else
    echo "⚠️  CSS file reference not found"
fi

if echo "$response" | grep -q "app.js"; then
    echo "✅ JavaScript file reference found"
else
    echo "⚠️  JavaScript file reference not found"
fi

# Sign in as a throwaway user, which creates it; it is deleted again at the end. The code comes from the dev mailbox.
email="smoke-$$-$RANDOM@example.com"
verifier=$(openssl rand -hex 32)
challenge=$(printf %s "$verifier" | openssl dgst -sha256 -binary | openssl base64 | tr '+/' '-_' | tr -d '=')
http --ignore-stdin -q POST :4000/api/v1/login "login[email]=$email" "login[challenge]=$challenge"
sleep 1
code=$(http --ignore-stdin -b -a "${BASIC_AUTH_USERNAME:-specialUserName}:${BASIC_AUTH_PASSWORD:-superSecretPassword}" \
    :4000/dev/mailbox/json --pretty=none | grep -oE "[A-Z2-7]{4}-[A-Z2-7]{4}" | head -1)
token=$(http --ignore-stdin -b --pretty=none POST :4000/api/v1/session "login[code]=$code" "login[verifier]=$verifier" |
    sed -n 's/.*"token":"\([^"]*\)".*/\1/p')
api() { http --ignore-stdin -b --pretty=none -A bearer -a "$token" "$@"; }

# Test API endpoint
echo "🔌 Testing API endpoint..."
api_response=$(api :4000/api/v1/foods)

if echo "$api_response" | grep -q '{"data":\[\]}'; then
    echo "✅ API endpoint responding correctly"
else
    echo "⚠️  API endpoint response: $api_response"
fi

# Test time endpoint
echo "⏰ Testing time endpoint..."
time_response=$(api :4000/api/v1/time_now)

if echo "$time_response" | grep -q '"time"'; then
    echo "✅ Time endpoint responding correctly"
    echo "   Response: $time_response"
else
    echo "⚠️  Time endpoint not working properly"
fi

api DELETE :4000/api/v1/users/me

echo "🎉 Server test completed!"