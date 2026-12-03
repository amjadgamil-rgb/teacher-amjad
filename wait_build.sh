while ps aux | grep -v grep | grep -q "gradle :app:assembleRelease"; do
  sleep 2
done
echo "Build finished"
